"""Validate exact Phase 9 runtime counts, data integrity and launcher access."""
import json, pathlib, xml.etree.ElementTree as ET, re, unicodedata
from collections import Counter
root=pathlib.Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets';courses=assets/'courses';curr=assets/'curriculum'
def qcheck(q):
 assert all(q[k] for k in ('question_id','question_ja','explanation_id','explanation_ja')),q
 assert len(q['options_id'])==len(q['options_ja'])==3,q
 assert len(set(q['options_id']))==len(set(q['options_ja']))==3,q
 assert 0<=q['answer']<3,q
def load(path):return json.loads(path.read_text())
for name,n,topics,questions in [('ssw',10,61,191),('bunpou',665,665,1995)]:
 d=load(courses/(name+'.json'));chs=d['chapters']
 assert len(chs)==n and len(set(c['id'] for c in chs))==n
 ts=[t for c in chs for t in c['topics']]
 qs=[q for t in ts for q in t['questions']]
 assert len(ts)==topics and len(qs)==questions
 assert all(3<=len(t['questions'])<=10 for t in ts)
 assert all(t[k] for t in ts for k in ('title_id','title_ja','theory_id','theory_ja','example_id','example_ja'))
 for q in qs:qcheck(q)
 if name=='bunpou':
  assert Counter(c['level'] for c in chs)=={'N5':111,'N4':117,'N3':128,'N2':158,'N1':151}
  assert sum(len(t['examples']) for t in ts)==1943
 else:
  all_eval=[]
  for c in chs:
   e=c['evaluation'];ids=set(e['review_pool_topic_ids'])
   pool=[q for t in c['topics'] if t['id'] in ids for q in t['questions']]
   assert len(pool)>=5 and e['review_sample_count']==5 and len(e['questions'])==3
   assert len(ids)==len(c['topics'])
   for q in e['questions']:qcheck(q)
   all_eval+=e['questions']
  assert len(all_eval)==30
 print('PASS',name,n,'chapters',topics,'topics',questions,'questions')
old=load(root/'voicepack_audit/manifest.json')['clips']
new=load(assets/'hime/manifest_v2.2_addon.json')['clips']
def norm(s):return re.sub(r'\s+',' ',unicodedata.normalize('NFKC',s).casefold()).strip().rstrip('。.')
jp={(norm(c['kanji']),norm(c['hiragana'])):c['path'] for c in old if c['category']=='vocabulary'}
indo={norm(c['target_text']):c['path'] for c in new if c['category']=='meaning'}
coverage=load(curr/'audio_coverage.json')
ks=vs=qs=ids=examples=0
for lv,kcount,vcount,idcount in [('N5',84,674,674),('N4',169,630,630),('N3',387,1658,1658),('N2',398,1776,0),('N1',1345,3070,0)]:
 k=load(curr/'kanji'/f'{lv}.json');v=load(curr/'vocab'/f'{lv}.json')
 assert len(k)==kcount and len(v)==vcount and len({r['id'] for r in k})==kcount and len({r['id'] for r in v})==vcount
 assert sum(bool(r.get('meaning_id')) for r in v)==idcount
 for r in k:
  assert r['level']==lv and r['meaning_id'] and len(r['questions'])==3
  for q in r['questions']:
   assert q['question'] and q['explanation'] and len(q['options'])==3 and 0<=q['answer']<3
 for r in v:
  assert r['level']==lv and r['word'] and r['reading']
  assert r.get('audio_ja')==jp.get((norm(r['word']),norm(r['reading'])))
  assert r.get('audio_id')==(indo.get(norm('Artinya '+r['meaning_id'])) if r.get('meaning_id') else None)
  for audio in ('audio_ja','audio_id'):
   if audio in r:assert (assets/r[audio]).is_file()
  examples+=len(r.get('examples_bilingual',[]))
 assert coverage[lv]=={'words':len(v),'id_gloss':idcount,'audio_ja':sum(bool(r.get('audio_ja')) for r in v),'audio_id':sum(bool(r.get('audio_id')) for r in v)}
 ks+=len(k);vs+=len(v);qs+=sum(len(r['questions']) for r in k);ids+=idcount
 print('PASS JLPT',lv,kcount,'kanji',vcount,'vocabulary',idcount,'Indonesian glosses')
assert (ks,vs,qs,ids,examples)==(2383,7808,7149,2962,145)
m=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot();ns='{http://schemas.android.com/apk/res/android}'
activities=m.find('application').findall('activity')
assert any(a.get(ns+'name')=='.StudyHomeActivity' and a.find('intent-filter') is not None for a in activities)
assert all(any(a.get(ns+'name')==name and a.get(ns+'exported')=='false' for a in activities) for name in ('.JlptActivity','.CourseActivity','.MainActivity','.ManualActivity'))
assert (curr/'licenses'/'OpenJLPT_LICENSE').is_file()
print('PASS all Phase 9 counts: 2383 kanji/7149 questions, 7808 words/2962 Indonesian glosses, 145 bilingual examples, 665 Bunpou/1995 exercises, 61 SSW subtopics/221 questions')
