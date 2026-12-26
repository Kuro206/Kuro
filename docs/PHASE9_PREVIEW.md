# Kuro Study 3.9.2 Preview — Phase 9 + Hybrid Voice

This build is a testing checkpoint, not a final curriculum release. It preserves the old Minna I/II legacy data (50 chapters, 250 vocabulary items), original manual activity and voice-only learning path. The V2.2 audio addon supplies 250 Indonesian gloss readings and 15 result variations; the 283 V2.1 clips remain unchanged. Reveal waits for the Japanese reading and Indonesian meaning before advancing.

The new JLPT native path has all Phase 9 kanji and vocabulary grouped into sets of up to 25; kanji reference and manual multiple-choice practice (3 lives, three wrong attempts, half-heart reveal, skip, automatically advances after correction); self-assessed Japanese–Indonesian flashcards for localized vocabulary; word and source-example browsing; hybrid Zeta / Android TTS for all reference rows and corrections. An exact compatible clip is preferred; each missing language uses installed device TTS. The microphone voice path is also available for each JLPT level and kind. Minna I & II remain in the original 50-chapter screen; the full textbook-specific list is not yet available.

- Kanji: 2,383, 7,149 practice questions. N5–N3 (640 characters) have revised primary glosses and 2,410 examples linked; N2–N1 glosses remain draft.
- Vocabulary: 7,808 records from N5–N1; 2,962 Indonesian glosses (N5–N3), 145 original bilingual examples. N2–N1 4,846 entries are browsable Japanese–English references, with Indonesian practice disabled pending localization. Source examples in English are labeled. No claim of comprehensive official JLPT coverage.
- Bunpou: 665 units (N5 111, N4 117, N3 128, N2 158, N1 151), 1,943 translated examples, 1,995 exercises. Minna companion paths are related-level views, not chapter-exact textbook mappings.
- SSW: 10 chapters, 61 subtopics, 191 topic practice questions and 30 scenario evaluation questions. Guided end-of-chapter evaluation draws 5 review questions + 3 new scenario questions, shuffled; separate chapter practice uses topic questions. Theory, prompts and feedback have Indonesian/Japanese modes, are available manually or with automated hybrid narration (answer selection is still touch-based), and have no life/time limit. Supplementary learning material, not reproducing or claiming to replace the official OTAFF module; facts and scope still need final review.
- New lesson datasets and course progress use a new preference namespace to avoid resuming stale queues; previous legacy course preferences remain intact on device, and old Kanji progress is unchanged. New JLPT best scores persist; in-progress JLPT drills are session-only.
- Source and attribution included in assets/curriculum/licenses. Raw candidates and untranslated development source archives are retained in separate Phase 9 checkpoint, not installed as lesson duplicates.

## Validation before APK

Run tests/manual_logic.cjs, tests/verify_zeta.py, tests/verify_courses.py and the Java ZetaRoutingTest via CI. The APK workflow verifies the version, signature, all 548 M4A paths, hashes and noCompress, and every curriculum/course asset against the source bytes. A local syntax check is not an Android build. Verify APK on POCO F7, including new menus, progression, sound and microphone behavior.

## Hybrid audio
No new audio files are generated; runtime uses installed offline-capable Android TTS voices. Japanese readings and Indonesian glosses are separate segments; English reference glosses use English TTS. Missing language data produces a visible warning. Push branch kuro-study-v3.9.2-hybrid does not trigger the APK workflow; build is separate and only when requested.
