import argparse, json, hashlib, re, subprocess
from pathlib import Path
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
parser=argparse.ArgumentParser()
parser.add_argument('--decode',action='store_true')
parser.add_argument('--legacy-backup',type=Path,help='Optional external backup of pre-V2.1 audio')
parser.add_argument('--pre-addon-backup',type=Path,help='Backup of complete hime folder before V2.2')
args=parser.parse_args()
p=Path(__file__).resolve().parents[1]
a=p/'app/src/main/assets'
m=json.loads((p/'voicepack_audit/manifest.json').read_text())
clips=m['clips']
assert m['voice']['name']=='Zeta'
assert Counter(c['category'] for c in clips)=={'utama':8,'tutorial':8,'reactions':12,'results':5,'vocabulary':250}
assert len({c['path'] for c in clips})==283
addon=json.loads((a/'hime/manifest_v2.2_addon.json').read_text())
assert addon['voice']['name']==m['voice']['name']=='Zeta' and addon['addon_only']
if 'voice_id' in m['voice']:assert addon['voice']['voice_id']==m['voice']['voice_id']
added=addon['clips']
assert Counter(c['category'] for c in added)=={'meaning':250,'result_variant':15}
assert len({c['path'] for c in added})==265
assert not ({c['path'] for c in clips}&{c['path'] for c in added})
all_clips=clips+added
assert {str(f.relative_to(a)) for f in a.rglob('*.m4a')}=={c['path'] for c in all_clips}
assert len(all_clips)==548

for c in all_clips:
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
if args.pre_addon_backup is not None:
 b=args.pre_addon_backup
 assert {str(f.relative_to(b)) for f in b.rglob('*.m4a')}=={c['path'].removeprefix('hime/') for c in clips}
 for f in b.rglob('*'):
  if f.is_file():assert f.read_bytes()==(a/'hime'/f.relative_to(b)).read_bytes(),f
assert not any(x.name in ('master','scripts','manifest.json','VoicePack_Preview.html','.env','.env.example') for x in a.rglob('*'))
main=(src/'MainActivity.java').read_text()
assert 'TextToSpeech' not in main and 'tts.' not in main
assert 'HybridVoice.word(current,asset,meaning)' in main
assert 'hybrid().play(clips.toArray(new HybridVoice.Part[0])' in main
assert 'ZetaVocabulary.path(current)' in main and 'ZetaVocabulary.meaningPath(current)' in main
assert 'ZetaResults.path(band,variation)' in main
assert 'prefs.edit().putInt(preference,variation)' in main
assert 'failed->finishCorrection(token,failed)' in main
assert 'return "hime/meanings/"+japanese.substring("hime/vocabulary/".length());' in (src/'ZetaVocabulary.java').read_text()
meanings={c['vocab_id']:c for c in added if c['category']=='meaning'}
assert len(meanings)==250
for c in voc:
 n=meanings[c['vocab_id']]
 assert all(n[k]==c[k] for k in ('vocab_id','chapter','chapter_order','kanji','hiragana','romaji','meaning_id')),(c,n)
 assert n['path']==c['path'].replace('/vocabulary/','/meanings/') and n['language']=='id'
 assert c['duration_sec']+n['duration_sec']<12
variants=[c for c in added if c['category']!='meaning']
assert len(variants)==15
expected_variants=set()
for start,end,prefix in [(0,39,'fail_00_39'),(40,59,'fail_40_59'),(60,79,'fail_60_79'),(80,99,'pass_80_99'),(100,100,'perfect_100')]:
 for v in range(1,4):expected_variants.add((start,end,v,f'hime/result_variants/result_{prefix}_{v:02d}.m4a'))
assert {(c['score_min'],c['score_max'],c['variation'],c['path']) for c in variants}==expected_variants
assert all(c['status']=='validated' for c in added)
encourage=main.split('private void encourageAfterFail(){',1)[1].split('private void finishVoiceSession(){',1)[0]
assert 'playSequence' not in encourage and 'playNamed' not in encourage
assert not any(n.name in ('master','master_wav','raw') for n in a.rglob('*'))

for f in re.findall(r'"(hime/[^"\n]+\.m4a)"',main):assert (a/f).is_file(),f
if args.decode:
 def decode(c):
  f=a/c['path']
  x=subprocess.run(['ffprobe','-v','error','-select_streams','a:0','-show_entries','stream=codec_name,profile,sample_rate,channels,duration','-of','json',str(f)],capture_output=True,text=True,check=True)
  s=json.loads(x.stdout)['streams'][0]
  assert s['codec_name']=='aac' and s['profile']=='LC' and s['sample_rate']=='44100' and s['channels']==1 and float(s['duration'])>0,c['path']
  subprocess.run(['ffmpeg','-v','error','-xerror','-i',str(f),'-map','0:a:0','-f','null','-'],capture_output=True,check=True)
 with ThreadPoolExecutor(max_workers=8) as pool:list(pool.map(decode,all_clips))
print('PASS: 548 clips/hash (283 V2.1 unchanged + 265 V2.2); 250 exact bilingual mappings; 15 result variants; backup and packaging; correction route.'+(' All 548 decoded.' if args.decode else ''))
