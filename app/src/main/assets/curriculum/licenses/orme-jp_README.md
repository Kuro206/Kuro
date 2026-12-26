# JLPT kanji lists (N5–N1) with meanings in 44 languages

All 2,383 kanji of the JLPT N5–N1 lists, as JSON, CSV and plain text. For each kanji: its JLPT level, a study order within the level, on'yomi, kun'yomi, the meaning in 44 languages, and example words with readings.

This is the data behind [Kanji Key](https://orme.jp/kanji-key/), an iPhone app that asks you to write a kanji from memory before it opens Instagram, TikTok or any app you pick. Browsable tables of the same lists: [orme.jp/kanji-key/jlpt](https://orme.jp/kanji-key/jlpt/).

| Level | Kanji | Cumulative | Plain list | CSV |
|---|---:|---:|---|---|
| N5 | 80 | 80 | [n5.txt](n5.txt) | [csv/n5.csv](csv/n5.csv) |
| N4 | 166 | 246 | [n4.txt](n4.txt) | [csv/n4.csv](csv/n4.csv) |
| N3 | 372 | 618 | [n3.txt](n3.txt) | [csv/n3.csv](csv/n3.csv) |
| N2 | 368 | 986 | [n2.txt](n2.txt) | [csv/n2.csv](csv/n2.csv) |
| N1 | 1,397 | 2,383 | [n1.txt](n1.txt) | [csv/n1.csv](csv/n1.csv) |

Everything in one file: [jlpt-kanji.json](jlpt-kanji.json) (one kanji per line) or [csv/jlpt-kanji-all.csv](csv/jlpt-kanji-all.csv).

The JLPT has not published official kanji lists since 2010. These levels follow Jonathan Waller's lists, which most learners, textbooks and apps use.

## Format

`jlpt-kanji.json` is an array. Each entry:

```json
{
  "kanji": "一",
  "jlpt": "N5",
  "order": 1,
  "onyomi": ["イチ", "イツ"],
  "kunyomi": ["ひと", "ひと.つ"],
  "meanings": {"en": "one", "fr": "un", "es": "uno", "...": "..."},
  "words": [{"word": "十一", "reading": "じゅういち", "meanings": {"en": "eleven", "...": "..."}}]
}
```

- `order`: the order in which Kanji Key teaches the kanji of that level (1 = first)
- `kunyomi`: the part after `.` is okurigana (`ひと.つ` = 一つ)
- `meanings`: keyed by language code (below)
- The CSV files have one column per language (`meaning_en` … `meaning_he`) and the first example word

Languages (44): en English, fr French, es Spanish, de German, it Italian, pl Polish, hi Hindi, ar Arabic, ru Russian, pt Portuguese, bn Bengali, id Indonesian, ur Urdu, vi Vietnamese, ha Hausa, tr Turkish, te Telugu, mr Marathi, pa Punjabi, sw Swahili, fil Filipino, ta Tamil, fa Persian, th Thai, jv Javanese, ko Korean, ms Malay, gu Gujarati, am Amharic, kn Kannada, ne Nepali, uz Uzbek, nl Dutch, si Sinhala, mn Mongolian, uk Ukrainian, km Khmer, ro Romanian, cs Czech, my Burmese, sv Swedish, el Greek, hu Hungarian, he Hebrew.

## Sources and license

- Readings and English meanings: [KANJIDIC2](https://www.edrdg.org/wiki/index.php/KANJIDIC_Project); example words: [JMdict](https://www.edrdg.org/wiki/index.php/JMdict-EDICT_Dictionary_Project). Both are the property of the [Electronic Dictionary Research and Development Group](https://www.edrdg.org/) and used in conformance with the Group's [licence](https://www.edrdg.org/edrdg/licence.html) (CC BY-SA 4.0).
- JLPT levels: Jonathan Waller's lists ([tanos.co.uk](http://www.tanos.co.uk/jlpt/), CC BY), via [kanji-data](https://github.com/davidluzgouveia/kanji-data) (MIT).
- How readings and meanings were chosen: for the N5 and N4 kanji, each row has one reading (the most common one, with okurigana) and one short meaning, chosen together in a single table so that they match; rarer readings were left out. For N3–N1, the reading is picked by a simple rule and the meaning is the first one or two English meanings in KANJIDIC2.
- Example words are JMdict entries with a priority tag (news1, ichi1, spec1, spec2 or gai1) that contain the kanji: 2 per kanji for N5–N2, 3 for N1.
- English meanings come from KANJIDIC2 and JMdict. Meanings in other languages (for kanji and example words) were translated from the English with an LLM (Claude); the French, Spanish and German glosses in KANJIDIC2 and JMdict were not used.
- **English, French, Spanish and Polish: all kanji meanings and example-word meanings were reviewed by native speakers**, who also used the Kanji Key app for about two weeks and gave feedback.
- **The other 40 languages are LLM translations that have not been reviewed by native speakers.** They may contain mistakes: issues and pull requests are welcome.

This dataset is shared under [CC BY-SA 4.0](LICENSE). If you use it, please credit the sources above and link to this repository.

Not affiliated with or endorsed by the Japan Foundation or JEES, which run the JLPT.

Made by [orme](https://orme.jp/), the team behind [Kanji Key](https://orme.jp/kanji-key/).
