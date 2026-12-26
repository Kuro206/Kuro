from pathlib import Path
import json
OUT=Path(__file__).parent/'app/src/main/assets/courses'; OUT.mkdir(parents=True,exist_ok=True)
def pair(s):
 a,b=s.split('~',1);return a,b
def q(prompt,correct,wrong1,wrong2,why):
 i,j=pair(prompt); opts=[pair(a) for a in (correct,wrong1,wrong2)]; ex,exj=pair(why)
 return dict(question_id=i,question_ja=j,options_id=[x[0] for x in opts],options_ja=[x[1] for x in opts],answer=0,explanation_id=ex,explanation_ja=exj)
def topic(title,theory,example,questions,terms=''):
 t,tj=pair(title); a,b=pair(theory); e,ej=pair(example)
 return dict(title_id=t,title_ja=tj,theory_id=a,theory_ja=b,example_id=e,example_ja=ej,questions=questions,terms=terms)
def chapter(id,title,topics,level=''):
 a,b=pair(title);return dict(id=id,title_id=a,title_ja=b,topics=topics,level=level)
def save(name,chs):
 (OUT/(name+'.json')).write_text(json.dumps(dict(version=1,scope='Materi awal orisinal; bukan salinan buku atau soal resmi.',chapters=chs),ensure_ascii=False,indent=None))
# Each item gives a short original lesson and three direct, unrelated-to-other-topic checks.
def s(title,theory,example,terms,questions):
 return topic(title,theory,example,[q(*x) for x in questions],terms)
ssw=[]
ssw.append(chapter('ssw01','Dasar produksi makanan~食品製造（しょくひんせいぞう）の基本（きほん）',[
s('Tanggung jawab pekerja~作業者（さぎょうしゃ）の責任（せきにん）','Tujuan produksi bukan sekadar jumlah. Produk harus sesuai spesifikasi, aman, dan dapat ditelusuri. Ikuti prosedur kerja, laporkan penyimpangan, serta jangan menebak keputusan yang berada di luar kewenangan.~製造（せいぞう）では量（りょう）だけでなく、安全（あんぜん）と品質（ひんしつ）も大切（たいせつ）です。手順（てじゅん）を守（まも）り、異常（いじょう）を報告（ほうこく）しましょう。','Label tidak cocok: pisahkan dan lapor sebelum melanjutkan.~ラベルが違（ちが）うときは、製品（せいひん）を分（わ）けて報告（ほうこく）します。','製造（せいぞう）= produksi\n品質（ひんしつ）= kualitas\n報告（ほうこく）= laporan',[
('Apa prioritas produk?~製品（せいひん）で大切なことは？','Aman dan sesuai spesifikasi~安全（あんぜん）で規格（きかく）に合う','Jumlah saja~量だけ','Warna kemasan saja~袋の色だけ','Keamanan dan spesifikasi harus dipenuhi, bukan hanya target produksi.~安全と規格の両方が必要です。'),
('Label tidak sesuai. Apa yang dilakukan?~ラベルが違う場合は？','Pisahkan, laporkan~分けて報告する','Tetap kirim~出荷する','Sembunyikan~隠す','Pisahkan produk dan ikuti instruksi penanggung jawab.~製品を分け、責任者の指示に従います。'),
('Siapa yang memutuskan penyimpangan di luar kewenangan?~権限外の異常は誰に相談する？','Penanggung jawab~責任者（せきにんしゃ）','Pelanggan acak~客','Tidak seorang pun~誰でもない','Pekerja wajib melapor kepada orang berwenang.~責任者に報告します。')]),
s('Alur dan pencatatan~工程（こうてい）と記録（きろく）','Kenali alur penerimaan, pengolahan, pengemasan dan pengiriman. Catatan lot dan proses membantu menelusuri produk jika terjadi masalah. Isi catatan saat pengamatan dilakukan.~受入（うけいれ）、加工（かこう）、包装（ほうそう）、出荷（しゅっか）の流れを確認し、ロットと作業記録を残します。','Catat kode lot pada formulir sesuai prosedur.~手順に従ってロット番号を記録します。','工程（こうてい）= proses\n記録（きろく）= catatan\n出荷（しゅっか）= pengiriman',[
('Apa manfaat kode lot?~ロット番号の目的は？','Menelusuri produk~製品の追跡','Menghias label~飾り','Mengubah rasa~味を変える','Kode lot menghubungkan produk dengan catatan produksi.~ロットは製品と記録を結びます。'),
('Kapan catatan perlakuan dicatat?~記録はいつ行う？','Saat pengamatan~確認した時','Bulan depan~来月','Hanya saat audit~監査の時だけ','Pencatatan tepat waktu mengurangi kesalahan ingatan.~その場で記録します。'),
('Setelah pengemasan, langkah akhir umum?~包装後の一般的な最終工程は？','Pengiriman sesuai pemeriksaan~確認後の出荷','Penerimaan bahan lagi~原料受入','Membuang semua produk~全製品廃棄','Produk yang memenuhi persyaratan dikirim sesuai prosedur.~規格品を手順通り出荷します。')])]))
ssw.append(chapter('ssw02','Bahaya pangan~食品（しょくひん）の危害（きがい）',[
s('Bahaya biologis~生物的危害（せいぶつてききがい）','Mikroorganisme patogen dapat mencemari makanan. Cegah kontaminasi silang, jaga kebersihan, dan patuhi suhu serta waktu yang ditentukan fasilitas. Penampilan makanan saja tidak membuktikan keamanan.~病原微生物（びょうげんびせいぶつ）の汚染を防ぐため、衛生管理（えいせいかんり）、交差汚染防止、定められた温度・時間管理を行います。','Gunakan alat terpisah untuk bahan mentah dan produk siap makan sesuai aturan.~生原料とそのまま食べる製品の器具を区別します。','微生物（びせいぶつ）= mikroorganisme\n汚染（おせん）= kontaminasi',[
('Contoh bahaya biologis?~生物的危害の例は？','Bakteri patogen~病原菌','Pecahan kaca~ガラス片','Sisa deterjen~洗剤残留','Bakteri patogen adalah bahaya biologis.~病原菌は生物的危害です。'),
('Apa cara mencegah kontaminasi silang?~交差汚染を防ぐ方法は？','Pisahkan alat mentah dan matang~器具を区別する','Pakai alat kotor yang sama~同じ汚れた器具を使う','Abaikan kebersihan~衛生を無視する','Pemisahan alat membantu mencegah perpindahan pencemar.~器具の区別で汚染を防ぎます。'),
('Makanan tampak normal. Apakah pasti aman?~外観が正常なら必ず安全？','Tidak selalu~必ずしも安全でない','Selalu aman~必ず安全','Tidak perlu kontrol~管理不要','Bahaya mikroba tidak selalu terlihat.~微生物は見えないことがあります。')]),
s('Bahaya fisik, kimia, alergen~物理的・化学的危害とアレルゲン','Benda asing seperti kaca adalah bahaya fisik; residu kimia dapat menjadi bahaya kimia. Alergen perlu pengendalian khusus. Gunakan bahan teridentifikasi dan laporkan dugaan kontaminasi.~異物、化学物質、アレルゲンの混入を防ぎます。表示や分別を確認し、異常を報告します。','Jika wadah bahan kimia bocor di dekat produk, hentikan area terdampak dan laporkan.~薬剤（やくざい）が漏（も）れたら、影響範囲の作業を止めて報告します。','異物（いぶつ）= benda asing\n洗剤（せんざい）= deterjen',[
('Pecahan kaca termasuk apa?~ガラス片は何の危害？','Fisik~物理的','Biologis~生物的','Tidak berbahaya~危害なし','Pecahan kaca adalah benda asing fisik.~ガラス片は物理的危害です。'),
('Apa tindakan jika bahan kimia bocor?~薬剤が漏れたら？','Hentikan area terdampak dan lapor~作業停止・報告','Campur ke produk~製品に混ぜる','Sembunyikan~隠す','Dugaan kontaminasi harus ditangani sesuai prosedur.~手順に従い、影響を管理します。'),
('Alergen dikendalikan dengan apa?~アレルゲン管理では何を確認？','Pemisahan dan label yang benar~分別と正しい表示','Warna seragam saja~制服の色','Kecepatan saja~速度だけ','Pemisahan dan label mengurangi risiko kontak silang dan salah informasi.~分別と表示が重要です。')])]))
ssw.append(chapter('ssw03','Higiene pekerja~作業者（さぎょうしゃ）の衛生（えいせい）',[
s('Cuci tangan dan kondisi kesehatan~手洗（てあら）いと健康（けんこう）','Cuci tangan sesuai prosedur sebelum memasuki area produksi dan setelah aktivitas yang dapat mengotori tangan. Laporkan gejala sakit atau luka kepada penanggung jawab sebelum bekerja.~入室前や手が汚れる作業後に手洗いを行い、体調不良や傷を責任者に報告します。','Sesudah dari toilet, ikuti prosedur cuci tangan sebelum kembali bekerja.~トイレの後は定められた手洗いを行います。','手洗（てあら）い= cuci tangan\n体調（たいちょう）= kondisi tubuh',[
('Kapan perlu cuci tangan?~手洗いが必要なのは？','Setelah dari toilet~トイレの後','Hanya hari libur~休日だけ','Tidak pernah~不要','Tangan dapat tercemar setelah dari toilet.~トイレ後は手洗いが必要です。'),
('Gejala sakit sebelum bekerja?~作業前に体調不良がある時？','Laporkan sebelum bekerja~作業前に報告','Sembunyikan~隠す','Tetap tanpa laporan~無報告で作業','Penanggung jawab menilai langkah yang aman.~責任者が対応を判断します。'),
('Sarung tangan menggantikan cuci tangan?~手袋は手洗いの代わり？','Tidak~いいえ','Ya selalu~いつもそう','Hanya jika berwarna putih~白なら','Sarung tangan tidak menggantikan prosedur higiene tangan.~手袋でも手洗いは必要です。')]),
s('Pakaian kerja dan benda pribadi~作業服（さぎょうふく）と持（も）ち物（もの）','Gunakan pakaian bersih dan perlengkapan pelindung sesuai area. Rambut harus tertahan; benda pribadi yang dilarang tidak boleh dibawa masuk. Periksa pakaian sebelum masuk.~清潔な作業服と指定の保護具を使い、髪を覆い、禁止された私物を持ち込みません。','Periksa penutup kepala sebelum masuk.~入室前に帽子（ぼうし）を確認します。','作業服（さぎょうふく）= pakaian kerja\n帽子（ぼうし）= penutup kepala',[
('Tujuan penutup kepala?~帽子の目的は？','Mencegah rambut jatuh~毛髪混入防止','Mengganti masker~マスクの代わり','Mempercepat mesin~機械を速くする','Penutup mengurangi risiko rambut jatuh ke produk.~毛髪の混入を防ぎます。'),
('Benda pribadi yang dilarang?~禁止された私物は？','Simpan di tempat yang ditentukan~指定場所に保管','Masukkan saku kerja~ポケットに入れる','Letakkan di bahan~原料に置く','Patuhi aturan area untuk mencegah benda asing.~異物防止のため規則を守ります。'),
('Pakaian kotor sebelum masuk?~汚れた作業服は？','Ganti sesuai prosedur~手順に従い交換','Abaikan~無視','Tutupi dengan kertas~紙で隠す','Pakaian harus bersih sesuai aturan.~清潔な作業服を使用します。')])]))
ssw.append(chapter('ssw04','Kebersihan area dan alat~清掃（せいそう）と器具（きぐ）',[
s('5S dan penyimpanan~5Sと保管（ほかん）','5S membantu membuat area teratur: memilah, menata, membersihkan, menjaga standar kebersihan dan membiasakan disiplin. Alat dikembalikan ke tempat yang ditentukan.~整理（せいり）、整頓（せいとん）、清掃（せいそう）、清潔（せいけつ）、しつけを習慣にします。','Simpan alat yang sudah diperiksa di tempat berlabel.~確認した器具を指定場所に戻します。','整理（せいり）= memilah\n整頓（せいとん）= menata',[
('Menata alat sesuai lokasi termasuk?~器具の定位置管理は？','Seiton~整頓','Pengiriman~出荷','Pengemasan~包装','Seiton mempermudah menemukan alat.~整頓は物を取り出しやすくします。'),
('Barang tak diperlukan di area?~不要な物は？','Pilah sesuai aturan~整理する','Simpan di jalur evakuasi~通路に置く','Campur dengan produk~製品と混ぜる','Seiri mengurangi barang tidak perlu dan hambatan.~整理で不要物を減らします。'),
('5S dilakukan kapan?~5Sはいつ行う？','Secara rutin~日常的に','Hanya saat inspeksi~検査時だけ','Tidak perlu~不要','5S adalah kebiasaan, bukan hanya kegiatan audit.~5Sを習慣化します。')]),
s('Pembersihan dan sanitasi~洗浄（せんじょう）と殺菌（さっきん）','Pembersihan menghilangkan kotoran; sanitasi sesuai prosedur menurunkan risiko mikroba. Ikuti konsentrasi, waktu kontak, pembilasan dan penyimpanan yang ditetapkan fasilitas, bukan perkiraan.~洗浄で汚れを除き、指定された方法で衛生管理を行います。薬剤の濃度や時間は手順に従います。','Gunakan bahan pembersih yang disetujui dan berlabel.~指定された表示付き洗浄剤を使用します。','洗浄（せんじょう）= pencucian\n清掃（せいそう）= pembersihan',[
('Apa tujuan pembersihan?~洗浄の目的は？','Menghilangkan kotoran~汚れを除く','Tambah kotoran~汚れを増やす','Mengubah label~表示を変える','Menghilangkan kotoran adalah tujuan pembersihan.~洗浄は汚れを除きます。'),
('Dosis bahan pembersih ditentukan bagaimana?~洗浄剤の濃度は？','Ikuti prosedur yang ditetapkan~指定手順に従う','Tebak~推測する','Selalu sebanyak mungkin~多ければよい','Gunakan spesifikasi yang telah ditetapkan.~指定濃度を守ります。'),
('Alat bersih disimpan di mana?~洗浄後の器具は？','Tempat bersih yang ditetapkan~指定の清潔な場所','Lantai~床','Di sampah~ごみ箱','Penyimpanan sesuai aturan mencegah kontaminasi kembali.~再汚染を防ぎます。')])]))
ssw.append(chapter('ssw05','Bahan baku dan penyimpanan~原料（げんりょう）と保管（ほかん）',[
s('Penerimaan bahan~原料（げんりょう）の受入（うけいれ）','Periksa identitas, kondisi kemasan, tanggal dan kondisi penerimaan sesuai spesifikasi. Bahan yang tidak sesuai dipisahkan dan dilaporkan.~受入時に品名、包装、期限、指定条件を確認し、不適合品は分けて報告します。','Kemasan robek: jangan langsung masukkan ke jalur produksi.~破損した原料をそのまま使いません。','原料（げんりょう）= bahan baku\n受入（うけいれ）= penerimaan',[
('Apa yang diperiksa saat penerimaan?~受入時の確認は？','Identitas dan kondisi sesuai spesifikasi~品名と規格条件','Warna kendaraan saja~車の色だけ','Nama pekerja saja~作業者名だけ','Bahan harus sesuai spesifikasi penerimaan.~受入規格を確認します。'),
('Kemasan rusak?~包装が破損した場合？','Pisahkan dan lapor~分けて報告','Pakai tanpa cek~確認せず使う','Tutup dengan label lain~別ラベルで隠す','Bahan rusak perlu penilaian sebelum digunakan.~使用前に判断が必要です。'),
('Jika tidak yakin identitas bahan?~品名が不明な場合？','Jangan gunakan sebelum jelas~確認まで使わない','Campur saja~混ぜる','Ganti nama sendiri~勝手に改名','Identitas bahan harus dipastikan.~品名を確認します。')]),
s('Rotasi stok dan suhu~在庫（ざいこ）と温度（おんど）','Rotasikan stok sesuai prosedur, misalnya yang kedaluwarsa lebih dahulu digunakan terlebih dahulu bila sesuai. Simpan bahan pada kondisi yang ditentukan dan catat penyimpangan suhu.~期限や手順に従って在庫を回転し、指定温度で保管します。異常は記録し報告します。','Periksa kode tanggal sebelum mengambil stok.~取り出す前に期限を確認します。','在庫（ざいこ）= stok\n温度（おんど）= suhu',[
('FEFO berarti?~FEFOの意味は？','Tanggal terdekat lebih dahulu~期限の早いものを先に','Bahan terbaru selalu dulu~新しいものから','Tanpa urutan~順番なし','Rotasi sesuai tanggal membantu mengurangi bahan melewati batas.~期限管理に役立ちます。'),
('Suhu di luar batas?~温度が基準外なら？','Catat dan laporkan~記録・報告','Ubah catatan~記録を書き換える','Abaikan~無視','Tindakan mengikuti prosedur penyimpangan.~手順に従って対応します。'),
('Bahan berlabel berbeda?~表示の異なる原料は？','Simpan sesuai kategori~分類して保管','Campur tanpa aturan~無秩序に混ぜる','Buang label~表示を捨てる','Pemisahan membantu identifikasi dan pengendalian.~分類は識別に役立ちます。')])]))
ssw.append(chapter('ssw06','Produksi dan kualitas~製造（せいぞう）と品質（ひんしつ）',[
s('Standar proses~工程（こうてい）の基準（きじゅん）','Ikuti formulasi, urutan, waktu dan kondisi proses yang ditetapkan. Jika parameter menyimpang, jangan mengoreksi dengan tebakan; hentikan atau tahan produk sesuai prosedur dan laporkan.~配合、順序、時間、条件の基準を守ります。異常時は勝手に調整せず報告します。','Jika nilai pengukuran melampaui batas, ikuti prosedur penanganan.~測定値が基準外なら手順に従います。','基準（きじゅん）= standar\n測定（そくてい）= pengukuran',[
('Apa yang menentukan parameter proses?~工程条件を決めるのは？','Standar yang ditetapkan~定められた基準','Perasaan~感覚','Warna seragam~制服の色','Gunakan standar proses yang berlaku.~工程基準を守ります。'),
('Nilai pengukuran di luar batas?~測定値が基準外なら？','Tahan/stop sesuai prosedur, lapor~手順で停止・報告','Ubah catatan~記録を変える','Langsung kirim~すぐ出荷','Produk perlu ditangani sesuai prosedur penyimpangan.~不適合の手順に従います。'),
('Boleh mengganti formulasi sendiri?~勝手に配合を変えてよい？','Tidak~いいえ','Selalu boleh~いつでも可','Jika terburu-buru~急ぐ時だけ','Perubahan harus diotorisasi.~変更には承認が必要です。')]),
s('Pengemasan dan pemeriksaan~包装（ほうそう）と検査（けんさ）','Periksa kemasan dan informasi label terhadap spesifikasi sebelum produk dilepas. Produk yang gagal pemeriksaan tidak dicampur dengan produk lulus.~包装と表示を規格と照合し、不合格品は合格品と区別します。','Segel tidak sempurna ditangani sebagai produk tidak sesuai.~密封不良は不適合品として扱います。','包装（ほうそう）= kemasan\n検査（けんさ）= pemeriksaan',[
('Segel rusak?~密封不良は？','Pisahkan produk~製品を分ける','Kirim~出荷','Sembunyikan~隠す','Produk tidak sesuai perlu dipisahkan.~不適合品を区別します。'),
('Label diperiksa terhadap apa?~表示は何と照合する？','Spesifikasi~規格','Warna favorit~好きな色','Ukuran meja~机の大きさ','Label harus sesuai spesifikasi produk.~表示は規格と照合します。'),
('Produk gagal pemeriksaan?~不合格品は？','Tidak dicampur dengan produk lulus~合格品と区別する','Campur~混ぜる','Label ulang tanpa izin~勝手に表示変更','Pemisahan menjaga status produk.~合否を明確にします。')])]))
ssw.append(chapter('ssw07','HACCP~HACCP（ハサップ）',[
s('Analisis bahaya dan titik kendali~危害分析（きがいぶんせき）と重要管理点（じゅうようかんりてん）','HACCP menilai bahaya pada alur proses dan mengendalikan langkah penting untuk menurunkan bahaya ke tingkat yang dapat diterima. CCP ditentukan oleh rencana fasilitas, bukan dipilih sembarang.~HACCPでは工程の危害を分析し、重要な管理点で危害を管理します。CCPは計画で定めます。','Pahami titik kendali pada bagian kerja melalui rencana fasilitas.~施設の計画で担当する管理点を確認します。','危害分析（きがいぶんせき）= analisis bahaya\n重要管理点（じゅうようかんりてん）= CCP',[
('HACCP berfokus pada apa?~HACCPの目的は？','Mengendalikan bahaya proses~工程の危害管理','Desain logo~ロゴ設計','Kecepatan tanpa batas~速度だけ','HACCP mengendalikan bahaya di sepanjang proses.~工程の危害を管理します。'),
('CCP dipilih berdasarkan apa?~CCPは何で決める？','Analisis dan rencana fasilitas~危害分析と計画','Acak~無作為','Selera pekerja~好み','CCP ditetapkan berdasarkan analisis bahaya.~危害分析に基づきます。'),
('Pengawasan HACCP hanya produk akhir?~HACCPは最終製品だけ？','Tidak, sepanjang proses~いいえ、工程全体','Ya~はい','Hanya kemasan~包装だけ','HACCP bersifat pencegahan dalam proses.~工程で予防的に管理します。')]),
s('Monitoring dan tindakan koreksi~監視（かんし）と是正（ぜせい）','Monitoring memeriksa kondisi kendali terhadap batas yang ditetapkan. Jika ada penyimpangan, ikuti tindakan koreksi, kelola produk terdampak, catat dan laporkan. Batas spesifik mengikuti rencana HACCP fasilitas.~定められた基準を監視し、逸脱時は是正措置、製品管理、記録、報告を行います。','Jangan menghapus pengukuran yang gagal; catat hasil sebenarnya.~不適合の測定値も正しく記録します。','監視（かんし）= pemantauan\n是正（ぜせい）= koreksi',[
('Monitoring membandingkan hasil dengan apa?~監視は何と比較する？','Batas yang ditetapkan~定められた基準','Warna pakaian~服の色','Ingatan saja~記憶だけ','Monitoring memakai kriteria yang ditetapkan.~基準との比較が必要です。'),
('Jika CCP menyimpang?~CCPの逸脱時は？','Ikuti koreksi dan lapor~是正措置・報告','Hapus catatan~記録を消す','Biarkan~放置','Tindakan koreksi dan pengelolaan produk harus sesuai rencana.~計画に従い是正します。'),
('Catatan penyimpangan harus?~逸脱の記録は？','Jujur dan tepat~正確に残す','Dihilangkan~消す','Dibuat setelah lupa~忘れてから書く','Catatan membantu penelusuran dan verifikasi.~記録は追跡と検証に役立ちます。')])]))
ssw.append(chapter('ssw08','Keselamatan kerja~労働安全（ろうどうあんぜん）',[
s('Bahaya mesin dan APD~機械（きかい）と保護具（ほごぐ）','Patuhi instruksi keselamatan mesin, jangan melepas pelindung, dan hindari menyentuh bagian bergerak. Pemeliharaan dilakukan oleh petugas berwenang dengan prosedur isolasi energi yang sesuai.~機械の安全手順を守り、ガードを外さず、動く部分に触れません。保守は権限のある担当者が行います。','Benda tersangkut: laporkan dan ikuti prosedur penghentian aman.~詰まりがあれば報告し、安全停止の手順に従います。','保護具（ほごぐ）= APD\n機械（きかい）= mesin',[
('Pelindung mesin boleh dilepas saat berjalan?~運転中にガードを外してよい？','Tidak~いいえ','Ya~はい','Jika cepat~急ぐなら','Pelindung mengurangi kontak dengan bagian berbahaya.~ガードは危険部との接触を防ぎます。'),
('Mesin tersangkut?~機械が詰まったら？','Ikuti prosedur aman dan lapor~安全手順・報告','Masukkan tangan~手を入れる','Paksa berjalan~無理に運転','Bagian bergerak dapat menyebabkan cedera.~可動部は危険です。'),
('APD dipilih berdasarkan apa?~保護具の選択は？','Risiko dan ketentuan kerja~危険と作業規則','Selera warna~色の好み','Tidak perlu~不要','APD mengikuti risiko dan aturan area.~危険に応じて指定品を使います。')]),
s('Slip, angkat beban, keadaan darurat~転倒（てんとう）と緊急時（きんきゅうじ）','Kendalikan risiko lantai licin, jalur terhalang dan beban. Ikuti pelatihan pengangkatan, gunakan alat bantu, dan ketahui jalur keluar serta tindakan darurat yang berlaku.~滑り、通路の障害物、荷物の危険を管理し、運搬方法と非常時の手順を守ります。','Laporkan tumpahan dan amankan area sesuai aturan.~こぼれを報告し、手順に従って安全を確保します。','転倒（てんとう）= terjatuh\n非常口（ひじょうぐち）= pintu darurat',[
('Lantai licin?~床が滑りやすい時？','Laporkan dan amankan area~報告し安全確保','Berlari~走る','Abaikan~無視','Penanganan tumpahan mencegah cedera.~滑りによるけがを防ぎます。'),
('Beban di luar kemampuan aman?~無理な重量の荷物は？','Gunakan bantuan sesuai prosedur~手順に従い補助を使う','Angkat sendiri paksa~無理に一人で持つ','Lempar~投げる','Gunakan cara angkat yang aman sesuai pelatihan.~安全な運搬方法を守ります。'),
('Jalur evakuasi harus?~避難通路は？','Bebas hambatan~障害物なし','Dipenuhi barang~荷物を置く','Dikunci tanpa aturan~勝手に施錠','Jalur evakuasi perlu dapat digunakan saat darurat.~非常時に通行できるようにします。')])]))
ssw.append(chapter('ssw09','Hitungan produksi~製造（せいぞう）の計算（けいさん）',[
s('Satuan berat dan jumlah~重（おも）さと数量（すうりょう）','Satu kilogram sama dengan seribu gram. Untuk kemasan dengan berat sama, total berat = jumlah × berat per kemasan. Pastikan satuan sama sebelum menghitung.~1kgは1000gです。同じ重さの製品では数量×一個の重さで合計を求めます。','10 kemasan × 200 g = 2.000 g = 2 kg.~10個×200g=2000g=2kg。','数量（すうりょう）= jumlah\n重量（じゅうりょう）= berat',[
('3000 gram berapa kg?~3000gは何kg？','3 kg~3kg','30 kg~30kg','0,3 kg~0.3kg','3000 dibagi 1000 = 3.~3000÷1000=3。'),
('8 kemasan × 250 g?~8個×250gは？','2 kg~2kg','20 kg~20kg','250 g~250g','8×250=2000 g=2 kg.~2000g=2kg。'),
('5 kg dibagi menjadi 10 kemasan sama?~5kgを10等分すると？','500 g~500g','50 g~50g','5 g~5g','5000 g ÷ 10 = 500 g.~5000÷10=500g。')]),
s('Persentase dan hasil~割合（わりあい）と歩留（ぶど）まり','Persentase = bagian dibagi total × 100. Bila 90 dari 100 produk lolos pemeriksaan, persentase lolos adalah 90%. Gunakan unit yang sama dan baca soal dengan hati-hati.~割合は部分÷全体×100です。100個中90個が合格なら90%です。','48 dari 60 lolos = 80%.~60個中48個は80%です。','割合（わりあい）= persentase\n合格（ごうかく）= lulus',[
('45 dari 50 lolos, persentasenya?~50個中45個の割合は？','90%~90%','45%~45%','5%~5%','45÷50×100=90%.~45÷50×100=90%。'),
('8 rusak dari 200, persentase rusak?~200個中8個の不良率は？','4%~4%','8%~8%','40%~40%','8÷200×100=4%.~8÷200×100=4%。'),
('75% dari 80 produk?~80個の75%は？','60~60','75~75','20~20','80×0,75=60.~80×0.75=60。')])]))
ssw.append(chapter('ssw10','Situasi kerja dan komunikasi~作業（さぎょう）と連絡（れんらく）',[
s('Instruksi dan pelaporan~指示（しじ）と報告（ほうこく）','Dengarkan instruksi, konfirmasi kembali jika tidak paham, dan laporkan kondisi yang memengaruhi kualitas atau keselamatan. Jangan lanjut dengan menebak instruksi.~指示を聞き、不明な点は確認し、品質や安全に関わる異常を報告します。','Jika belum mengerti: もう一度お願いします (mohon sekali lagi).~不明な時は「もう一度お願いします」と確認します。','指示（しじ）= instruksi\n確認（かくにん）= konfirmasi\n連絡（れんらく）= pemberitahuan',[
('Tidak memahami instruksi?~指示が分からない時？','Minta klarifikasi~確認する','Tebak~推測する','Abaikan~無視','Klarifikasi mencegah kesalahan kerja.~確認で誤作業を防ぎます。'),
('もう一度お願いします artinya?~「もう一度お願いします」の意味は？','Mohon sekali lagi~もう一度頼む','Sudah selesai~終わりました','Tidak penting~重要でない','Ungkapan ini meminta pengulangan secara sopan.~丁寧に繰り返しを頼む表現です。'),
('Siapa menerima laporan masalah?~異常は誰に報告する？','Penanggung jawab~責任者','Tak perlu siapa pun~誰にも不要','Orang acak~無関係な人','Laporkan kepada pihak berwenang sesuai prosedur.~手順で定めた責任者に報告します。')]),
s('Situasi gabungan~総合（そうごう）場面（ばめん）','Gabungkan prinsip keamanan, kualitas, pencatatan dan keselamatan. Pada situasi tidak normal, lindungi orang/produk, ikuti prosedur, dan informasikan kepada penanggung jawab. Jangan membuat keputusan di luar wewenang.~安全・品質・記録の原則を組み合わせます。異常時は人と製品を守り、手順に従って報告します。','Jika menemukan produk salah label, pisahkan dan catat sebelum penanganan lebih lanjut.~誤表示品を分けて記録し、対応を確認します。','異常（いじょう）= kondisi abnormal\n責任者（せきにんしゃ）= penanggung jawab',[
('Produk salah label di jalur?~誤表示品を発見したら？','Pisahkan dan lapor~分けて報告','Kirim cepat~急いで出荷','Abaikan~無視','Identifikasi dan pemisahan mencegah produk salah terkirim.~分別で誤出荷を防ぎます。'),
('Catatan pengukuran hilang?~測定記録がない時？','Laporkan, ikuti prosedur~報告し手順に従う','Karang nilai~数値を作る','Hapus lot~ロットを消す','Jangan mengarang data produksi.~記録を捏造しません。'),
('Prioritas jika bahaya terhadap pekerja?~作業者に危険がある時の優先は？','Keselamatan dan prosedur darurat~安全と緊急手順','Target jumlah~数量目標','Menutup laporan~隠す','Keselamatan manusia harus diprioritaskan.~人の安全を優先します。')])]))
save('ssw',ssw)
# Original grammar lessons. Every topic has three original fill-in examples with a single target construction.
def grammar(level,index,title,rule,example,items):
 questions=[]
 for prompt,right,w1,w2,meaning in items:
  questions.append(q('Lengkapi: '+prompt+'\nMaksud: '+meaning+'~空欄を埋めてください：'+prompt.split(' (')[0]+'\n目標：'+pair(title)[1],right+'~'+right,w1+'~'+w1,w2+'~'+w2,meaning+' '+pair(rule)[0]+'~'+pair(rule)[1]))
 return chapter(f'bun_{level.lower()}_{index}',title,[topic(title,rule,example,questions)],level)
b=[]
b.append(grammar('N5',1,'は — topik~は — 主題（しゅだい）','Partikel は menandai topik kalimat dan dibaca wa ketika berfungsi sebagai partikel.~「は」は文の主題を示し、助詞（じょし）のとき「わ」と発音します。','私は学生です。 = Saya pelajar.~私（わたし）は学生（がくせい）です。',[
('私（わたし）___ 学生（がくせい）です。','は','を','へ','Saya pelajar。'),('今日（きょう）___ 休（やす）みです。','は','を','で','Hari ini libur.'),('田中（たなか）さん ___ 先生（せんせい）です。','は','を','に','Tanaka adalah guru.')]))
b.append(grammar('N5',2,'を — objek~を — 目的語（もくてきご）','を menandai objek langsung dari perbuatan transitif; dibaca o.~「を」は動作の対象を示し、「お」と発音します。','水を飲みます。 = Minum air.~水（みず）を飲（の）みます。',[
('本（ほん）___ 読（よ）みます。','を','へ','と','Membaca buku.'),('水（みず）___ 飲（の）みます。','を','に','へ','Minum air.'),('パン ___ 食（た）べます。','を','へ','から','Makan roti.')]))
b.append(grammar('N5',3,'で — tempat tindakan~で — 動作（どうさ）の場所（ばしょ）','で menandai lokasi tempat suatu kegiatan berlangsung, bukan keberadaan benda.~「で」は動作が行われる場所を表します。','図書館で勉強します。 = Belajar di perpustakaan.~図書館（としょかん）で勉強（べんきょう）します。',[
('学校（がっこう）___ 勉強します。','で','を','へ','Belajar di sekolah.'),('店（みせ）___ パンを買います。','で','を','へ','Membeli roti di toko.'),('家（いえ）___ 料理します。','で','を','から','Memasak di rumah.')]))
b.append(grammar('N4',1,'〜てもいい — izin~〜てもいい — 許可（きょか）','Bentuk て diikuti もいい menyatakan izin. Pertanyaan てもいいですか meminta izin secara sopan.~「〜てもいい」は許可を表します。「〜てもいいですか」は許可を求めます。','ここで写真を撮ってもいいですか。 = Boleh mengambil foto di sini?~ここで写真（しゃしん）を撮（と）ってもいいですか。',[
('座（すわ）っ ___ いいですか。 (Boleh duduk?)','ても','ては','たら','Meminta izin duduk.'),('水を飲（の）ん ___ いいですか。 (Boleh minum?)','でも','では','だら','Meminta izin minum.'),('入（はい）っ ___ いいですか。 (Boleh masuk?)','ても','ては','たら','Meminta izin masuk.')]))
b.append(grammar('N4',2,'〜ながら — bersamaan~〜ながら — 同時（どうじ）','Batang bentuk ます + ながら mengungkapkan dua kegiatan oleh pelaku yang sama secara bersamaan.~動詞のます形の語幹＋ながらで、同じ人の二つの動作を表します。','音楽を聞きながら歩きます。 = Berjalan sambil mendengar musik.~音楽（おんがく）を聞（き）きながら歩（ある）きます。',[
('音楽を聞（き）き ___ 歩く。','ながら','ため','ので','Sambil mendengarkan musik.'),('テレビを見（み） ___ ご飯を食べる。','ながら','のに','から','Makan sambil menonton TV.'),('話（はな）し ___ 歩く。','ながら','まで','だけ','Berjalan sambil berbicara.')]))
b.append(grammar('N4',3,'〜たことがある — pengalaman~〜たことがある — 経験（けいけん）','Bentuk lampau biasa + ことがある menyatakan pernah melakukan sesuatu.~動詞のた形＋ことがあるは経験を表します。','日本へ行ったことがあります。 = Pernah pergi ke Jepang.~日本（にほん）へ行（い）ったことがあります。',[
('日本へ行（い）っ ___ ことがあります。','た','て','ます','Pernah pergi ke Jepang.'),('寿司を食（た）べ ___ ことがあります。','た','て','ます','Pernah makan sushi.'),('山に登（のぼ）っ ___ ことがあります。','た','て','ます','Pernah mendaki gunung.')]))
b.append(grammar('N3',1,'〜ようにする — membiasakan~〜ようにする — 努力（どりょく）','Bentuk kamus atau negatif + ようにする menunjukkan usaha membiasakan atau memastikan suatu tindakan.~辞書形またはない形＋ようにするは、習慣や努力を表します。','毎日運動するようにしています。 = Saya berusaha berolahraga setiap hari.~毎日（まいにち）運動（うんどう）するようにしています。',[
('毎日復習する ___ している。','ように','のに','だけに','Berusaha mengulang pelajaran setiap hari.'),('忘れない ___ する。','ように','せいで','ばかり','Berusaha tidak lupa.'),('早く寝る ___ している。','ように','わけで','として','Berusaha tidur lebih awal.')]))
b.append(grammar('N3',2,'〜わけではない — penyangkalan sebagian~〜わけではない — 部分否定（ぶぶんひてい）','わけではない menyangkal kesimpulan atau generalisasi tertentu, bukan selalu menyangkal semua hal.~「わけではない」はある判断や説明を部分的に否定します。','嫌いなわけではない。 = Bukannya saya tidak suka.~嫌（きら）いなわけではない。',[
('嫌いな ___ 。 (Bukannya tidak suka.)','わけではない','ところだ','ばかりだ','Menyangkal kesimpulan.'),('全部分かった ___ 。 (Bukan berarti paham semua.)','わけではない','はずだ','つもりだ','Tidak menggeneralisasi.'),('興味がない ___ 。 (Bukannya tidak tertarik.)','わけではない','ものだ','ことだ','Menyangkal kesan tidak tertarik.')]))
b.append(grammar('N3',3,'〜によって — bergantung pada~〜によって — 相違（そうい）','Nomina + によって dapat menyatakan perbedaan bergantung pada kondisi.~名詞＋によっては条件による違いを表します。','人によって考え方が違う。 = Cara berpikir berbeda tergantung orangnya.~人（ひと）によって考（かんが）え方（かた）が違（ちが）います。',[
('人 ___ 意見が違う。','によって','について','に対して','Pendapat berbeda tergantung orang.'),('天気 ___ 予定が変わる。','によって','に向かって','を通じて','Jadwal bergantung cuaca.'),('地域 ___ 習慣が異なる。','によって','に向けて','を除いて','Kebiasaan berbeda menurut wilayah.')]))
b.append(grammar('N2',1,'〜にもかかわらず — meskipun~〜にもかかわらず — 逆接（ぎゃくせつ）','にもかかわらず menunjukkan hasil yang bertentangan dengan ekspektasi berdasarkan keadaan sebelumnya; bernuansa formal.~「にもかかわらず」は予想に反する結果を表す、やや硬い表現です。','雨にもかかわらず、試合は行われた。 = Meskipun hujan, pertandingan diadakan.~雨（あめ）にもかかわらず、試合（しあい）は行（おこな）われた。',[
('雨 ___ 試合は行われた。','にもかかわらず','に際して','に沿って','Meskipun hujan.'),('反対 ___ 計画は進んだ。','にもかかわらず','に応じて','を通じて','Meskipun ada penolakan.'),('休日 ___ 働いている。','にもかかわらず','に先立ち','に基づき','Meskipun hari libur.')]))
b.append(grammar('N2',2,'〜に伴って — seiring~〜に伴って — 変化（へんか）','に伴って menyatakan suatu perubahan yang terjadi bersamaan atau sebagai konsekuensi perubahan lain.~「に伴って」は一つの変化に応じて別の変化が起こることを表します。','人口増加に伴って、需要も増えた。 = Seiring pertumbuhan penduduk, permintaan meningkat.~人口増加（じんこうぞうか）に伴って、需要（じゅよう）も増（ふ）えた。',[
('気温の上昇 ___ 電力需要が増えた。','に伴って','を問わず','に反して','Seiring kenaikan suhu.'),('成長 ___ 責任も増える。','に伴って','に限らず','を除いて','Seiring pertumbuhan.'),('技術の発展 ___ 生活が変わる。','に伴って','をめぐって','に反して','Seiring perkembangan teknologi.')]))
b.append(grammar('N2',3,'〜に応じて — sesuai~〜に応じて — 対応（たいおう）','に応じて berarti menyesuaikan sesuatu terhadap kondisi, kebutuhan, atau tingkat tertentu.~「に応じて」は条件や必要に合わせて対応することを表します。','能力に応じて課題を選ぶ。 = Memilih tugas sesuai kemampuan.~能力（のうりょく）に応じて課題（かだい）を選（えら）ぶ。',[
('年齢 ___ 内容を変える。','に応じて','に反して','を問わず','Menyesuaikan isi dengan usia.'),('需要 ___ 生産量を調整する。','に応じて','に先立って','を除いて','Menyesuaikan produksi dengan permintaan.'),('予算 ___ 計画を立てる。','に応じて','をめぐって','に反して','Membuat rencana sesuai anggaran.')]))
b.append(grammar('N1',1,'〜を余儀なくされる — terpaksa~〜を余儀（よぎ）なくされる','を余儀なくされる menunjukkan dipaksa oleh keadaan untuk menerima tindakan yang tidak diinginkan; formal.~「〜を余儀なくされる」は事情により望まない行為を強いられることを表します。','故障で運休を余儀なくされた。 = Terpaksa menghentikan layanan akibat kerusakan.~故障（こしょう）で運休（うんきゅう）を余儀（よぎ）なくされた。',[
('大雨で中止 ___ 。','を余儀なくされた','を皮切りにした','に至らなかった','Terpaksa membatalkan akibat hujan.'),('事情により延期 ___ 。','を余儀なくされた','をものともせず','を通じた','Terpaksa menunda.'),('故障で変更 ___ 。','を余儀なくされた','に先駆けた','に即した','Terpaksa mengubah.')]))
b.append(grammar('N1',2,'〜いかんにかかわらず — terlepas dari~〜いかんにかかわらず','Nomina + のいかんにかかわらず menyatakan keputusan berlaku terlepas dari jenis atau hasil kondisi itu.~「〜のいかんにかかわらず」は結果や内容がどうであっても関係ないことを表します。','結果のいかんにかかわらず、報告する。 = Melapor terlepas dari hasilnya.~結果（けっか）のいかんにかかわらず報告（ほうこく）する。',[
('結果の ___ 報告する。','いかんにかかわらず','もとで','一方で','Melapor terlepas dari hasil.'),('理由の ___ 期限を守る。','いかんにかかわらず','ために','反面','Mematuhi tenggat terlepas dari alasan.'),('天候の ___ 開始する。','いかんにかかわらず','途中で','かわりに','Mulai terlepas dari cuaca.')]))
b.append(grammar('N1',3,'〜に足る — layak~〜に足（た）る','Bentuk kamus + に足る berarti cukup layak untuk mendapatkan penilaian atau tindakan tertentu; bernuansa formal.~「〜に足る」は何かをするだけの価値や資格があることを表します。','信頼するに足る人だ。 = Orang yang layak dipercaya.~信頼（しんらい）するに足（た）る人（ひと）だ。',[
('信頼する ___ 人だ。','に足る','に反する','に限る','Orang yang layak dipercaya.'),('検討する ___ 提案だ。','に足る','に際する','を禁じる','Usulan yang layak ditinjau.'),('評価する ___ 成果だ。','に足る','に沿う','を問う','Hasil yang layak dihargai.')]))
save('bunpou',b)
for name in ('ssw','bunpou'):
 d=json.loads((OUT/(name+'.json')).read_text()); print(name,len(d['chapters']),sum(len(c['topics']) for c in d['chapters']),sum(len(t['questions']) for c in d['chapters'] for t in c['topics']))
