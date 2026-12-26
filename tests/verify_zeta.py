import argparse, json, hashlib, re, subprocess
from pathlib import Path
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
parser=argparse.ArgumentParser()
parser.add_argument('--decode',action='store_true')
parser.add_argument('--legacy-backup',type=Path,help='Optional external backup directory hime_legacy')
args=parser.parse_args()
p=Path(__file__).resolve().parents[1]
a=p/'app/src/main/assets'
m=json.loads((p/'voicepack_audit/manifest.json').read_text())
clips=m['clips']
assert m['voice']['name']=='Zeta'
assert Counter(c['category'] for c in clips)=={'utama':8,'tutorial':8,'reactions':12,'results':5,'vocabulary':250}
assert len({c['path'] for c in clips})==283
assert {str(f.relative_to(a)) for f in a.rglob('*.m4a')}=={c['path'] for c in clips}
for c in clips:
 f=a/c['path']
 assert len(f.read_bytes())==c['size_bytes'] and hashlib.sha256(f.read_bytes()).hexdigest()==c['sha256'],c['path']
words=[(i,j,*r.split('|')[:3]) for i,line in enumerate((a/'words.txt').read_text().splitlines(),1) for j,r in enumerate(line.split(';'),1) if len(r.split('|'))>=3]
voc=sorted((c for c in clips if c['category']=='vocabulary'),key=lambda c:(c['chapter'],c['chapter_order']))
assert [(c['chapter'],c['chapter_order'],c['kanji'],c['hiragana'],c['meaning_id']) for c in voc]==words
src=p/'app/src/main/java/id/kanjimaster'
rows=[json.loads('['+r+']') for r in re.findall(r'^\s+add\((.*)\);$',(src/'ZetaVocabulary.java').read_text(),re.M)]
assert len(rows)==250
assert {tuple(r) for r in rows}=={(c['kanji'],c['hiragana'],c['meaning_id'],c['path']) for c in voc}
backup=args.legacy_backup
if backup is not None:
 assert len(list(backup.glob('*.m4a')))==8 and len(list(backup.glob('*.png')))==3
 assert all((a/'hime'/f.name).read_bytes()==f.read_bytes() for f in backup.glob('*.png'))
assert not any(x.name in ('master','scripts','manifest.json','VoicePack_Preview.html','.env','.env.example') for x in a.rglob('*'))
main=(src/'MainActivity.java').read_text()
assert 'TextToSpeech' not in main and 'tts.' not in main
assert 'new String[]{"hime/reactions/reveal_01.m4a",asset}' in main
assert 'ZetaVocabulary.path(deck.get(i))' in main
for f in re.findall(r'"(hime/[^"\n]+\.m4a)"',main):assert (a/f).is_file(),f
if args.decode:
 def decode(c):
  f=a/c['path']
  x=subprocess.run(['ffprobe','-v','error','-select_streams','a:0','-show_entries','stream=codec_name,sample_rate,channels,duration','-of','json',str(f)],capture_output=True,text=True,check=True)
  s=json.loads(x.stdout)['streams'][0]
  assert s['codec_name']=='aac' and s['sample_rate']=='44100' and s['channels']==1 and float(s['duration'])>0,c['path']
  subprocess.run(['ffmpeg','-v','error','-xerror','-i',str(f),'-map','0:a:0','-f','null','-'],capture_output=True,check=True)
 with ThreadPoolExecutor(max_workers=8) as pool:list(pool.map(decode,clips))
print('PASS: 283 clips/hash; 250 exact vocab mapping; asset packaging (external backup optional); correction route.'+(' All 283 decoded.' if args.decode else ''))
