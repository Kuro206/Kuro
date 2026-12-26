from pathlib import Path
import json,unicodedata
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
src=root/'app/src/main/java/id/kanjimaster'
old=json.loads((root/'voicepack_audit/manifest.json').read_text())['clips']
new=json.loads((assets/'hime/manifest_v2.2_addon.json').read_text())['clips']
def norm(s):return unicodedata.normalize('NFKC',s).lower().strip().rstrip('。.')
def kana(s):return ''.join(chr(ord(c)-96) if 'ァ'<=c<='ヶ' else c for c in s.replace('-','').replace('.',''))
jp={c['path']:(c['kanji'],kana(c['hiragana'])) for c in old if c['category']=='vocabulary'}
id={c['path']:norm(c['target_text']) for c in new if c['category']=='meaning'}
count=0
for kind in ['kanji','vocab']:
 for level in ['N5','N4','N3','N2','N1']:
  p=assets/f'curriculum/{kind}/{level}.tsv'
  rows=json.loads(p.with_suffix('.json').read_text())
  entries=[line.split('\t') for line in p.read_text().splitlines()]
  assert len(rows)==len(entries)
  for row,(word,reading,meaning,ja,indo,readings) in zip(rows,entries):
   assert word==row.get('character',row.get('word')) and reading and meaning
   assert reading in readings.split('、')
   if ja:assert jp[ja]==(word,reading) and (assets/ja).is_file()
   if indo:assert id[indo]==norm('Artinya '+meaning) and (assets/indo).is_file()
   if meaning.startswith('EN · '):assert not indo
  count+=len(rows)
assert count==10191
hybrid=(src/'HybridVoice.java').read_text()
for s in ['new TextToSpeech','setLanguage(p.language)','isNetworkConnectionRequired','fallback(p,token)','onDone','onError','generation++','tts.shutdown()']:assert s in hybrid,s
for c in ['MainActivity','ManualActivity','JlptActivity','CourseActivity']:assert 'HybridVoice' in (src/(c+'.java')).read_text()
assert 'android.intent.action.TTS_SERVICE' in (root/'app/src/main/AndroidManifest.xml').read_text()
print('PASS: 10,191 JLPT rows aligned; exact Zeta links; all four activity routes and TTS visibility.')
