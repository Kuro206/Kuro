import json, pathlib, xml.etree.ElementTree as ET
from collections import Counter
root=pathlib.Path(__file__).resolve().parents[1]
a=root/'app/src/main/assets/courses'
for name,n,topics,questions in [('ssw',10,20,60),('bunpou',15,15,45)]:
 d=json.loads((a/(name+'.json')).read_text());chs=d['chapters']
 assert len(chs)==n and len(set(c['id'] for c in chs))==n
 ts=[t for c in chs for t in c['topics']]
 qs=[q for t in ts for q in t['questions']]
 assert len(ts)==topics and len(qs)==questions
 assert all(3<=len(t['questions'])<=10 for t in ts)
 assert all(t[k] for t in ts for k in ('title_id','title_ja','theory_id','theory_ja','example_id','example_ja'))
 for q in qs:
  assert all(q[k] for k in ('question_id','question_ja','explanation_id','explanation_ja'))
  assert len(q['options_id'])==len(q['options_ja'])==3
  assert len(set(q['options_id']))==len(set(q['options_ja']))==3
  assert 0<=q['answer']<3
 if name=='bunpou':assert Counter(c['level'] for c in chs)=={x:3 for x in ('N5','N4','N3','N2','N1')}
 print('PASS',name,n,'chapters',topics,'topics',questions,'questions')
m=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
activities=m.find('application').findall('activity')
assert any(a.get(ns+'name')=='.StudyHomeActivity' and a.find('intent-filter') is not None for a in activities)
assert any(a.get(ns+'name')=='.CourseActivity' and a.get(ns+'exported')=='false' for a in activities)
print('PASS native launcher and course activity')
