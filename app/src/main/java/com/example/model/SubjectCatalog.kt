package com.example.model

import androidx.compose.ui.graphics.Color

enum class SubjectCategory(val label: String) {
    ALL("Semua"),
    STEM("Sains & Hitung"),
    LANGUAGE("Bahasa"),
    SOCIAL("Sosial & Humaniora"),
    CREATIVE("Teknologi & Seni")
}

data class StudySubject(
    val id: String,
    val name: String,
    val shortDesc: String,
    val category: SubjectCategory,
    val accentHex: Long,
    val suggestedTopics: List<String>,
    val isCustom: Boolean = false
) {
    val accentColor: Color
        get() = Color(accentHex)
}

object SubjectCatalog {
    val builtInSubjects: List<StudySubject> = listOf(
        StudySubject(
            id = "matematika",
            name = "Matematika",
            shortDesc = "Aljabar, trigonometri, kalkulus & peluang",
            category = SubjectCategory.STEM,
            accentHex = 0xFF2563EB,
            suggestedTopics = listOf(
                "Persamaan Kuadrat",
                "Trigonometri Dasar",
                "Turunan & Limit",
                "Peluang & Statistika"
            )
        ),
        StudySubject(
            id = "fisika",
            name = "Fisika",
            shortDesc = "Mekanika, energi, listrik & gelombang",
            category = SubjectCategory.STEM,
            accentHex = 0xFF0D9488,
            suggestedTopics = listOf(
                "Hukum Newton & Gerak",
                "Usaha & Energi",
                "Listrik Dinamis",
                "Gelombang & Optik"
            )
        ),
        StudySubject(
            id = "kimia",
            name = "Kimia",
            shortDesc = "Stoikiometri, ikatan kimia & larutan",
            category = SubjectCategory.STEM,
            accentHex = 0xFF7C3AED,
            suggestedTopics = listOf(
                "Stoikiometri & Mol",
                "Ikatan Kimia",
                "Larutan Asam Basa",
                "Reaksi Redoks"
            )
        ),
        StudySubject(
            id = "biologi",
            name = "Biologi",
            shortDesc = "Sel, genetika, metabolisme & ekosistem",
            category = SubjectCategory.STEM,
            accentHex = 0xFF16A34A,
            suggestedTopics = listOf(
                "Struktur & Fungsi Sel",
                "Genetika & Pewarisan Sifat",
                "Sistem Peredaran Darah",
                "Ekologi & Rantai Makanan"
            )
        ),
        StudySubject(
            id = "bahasa_indonesia",
            name = "Bahasa Indonesia",
            shortDesc = "Tata bahasa, teks argumentasi & sastra",
            category = SubjectCategory.LANGUAGE,
            accentHex = 0xFFDC2626,
            suggestedTopics = listOf(
                "Kalimat Efektif & EYD",
                "Teks Eksposisi & Argumentasi",
                "Ide Pokok Paragraf",
                "Unsur Intrinsik Cerpen"
            )
        ),
        StudySubject(
            id = "bahasa_inggris",
            name = "Bahasa Inggris",
            shortDesc = "Grammar, tenses, reading & writing",
            category = SubjectCategory.LANGUAGE,
            accentHex = 0xFF0284C7,
            suggestedTopics = listOf(
                "Present & Past Tenses",
                "Conditional Sentences",
                "Reading Comprehension",
                "Passive Voice"
            )
        ),
        StudySubject(
            id = "sejarah",
            name = "Sejarah",
            shortDesc = "Nusantara, kemerdekaan & sejarah dunia",
            category = SubjectCategory.SOCIAL,
            accentHex = 0xFFB45309,
            suggestedTopics = listOf(
                "Proklamasi Kemerdekaan RI",
                "Kerajaan Hindu-Buddha & Islam",
                "Pergerakan Nasional",
                "Perang Dunia & Perang Dingin"
            )
        ),
        StudySubject(
            id = "geografi",
            name = "Geografi",
            shortDesc = "Bumi, atmosfer, peta & kependudukan",
            category = SubjectCategory.SOCIAL,
            accentHex = 0xFF059669,
            suggestedTopics = listOf(
                "Litosfer & Lempeng Tektonik",
                "Cuaca & Iklim (Atmosfer)",
                "Pemetaan & Penginderaan Jauh",
                "Dinamika Kependudukan"
            )
        ),
        StudySubject(
            id = "ekonomi",
            name = "Ekonomi",
            shortDesc = "Pasar, akuntansi dasar & kebijakan fiskal",
            category = SubjectCategory.SOCIAL,
            accentHex = 0xFFD97706,
            suggestedTopics = listOf(
                "Permintaan & Penawaran",
                "Persamaan Dasar Akuntansi",
                "Inflasi & Kebijakan Moneter",
                "Pendapatan Nasional"
            )
        ),
        StudySubject(
            id = "informatika",
            name = "Informatika",
            shortDesc = "Algoritma, logika pemrograman & basis data",
            category = SubjectCategory.CREATIVE,
            accentHex = 0xFF4F46E5,
            suggestedTopics = listOf(
                "Algoritma & Flowchart",
                "Struktur Data Dasar",
                "Basis Data & SQL",
                "Jaringan & Keamanan Digital"
            )
        ),
        StudySubject(
            id = "ppkn",
            name = "PPKn",
            shortDesc = "Pancasila, konstitusi, HAM & demokrasi",
            category = SubjectCategory.SOCIAL,
            accentHex = 0xFFE11D48,
            suggestedTopics = listOf(
                "Nilai-Nilai Pancasila",
                "Konstitusi UUD 1945",
                "Demokrasi & Lembaga Negara",
                "Hak dan Kewajiban Warga"
            )
        ),
        StudySubject(
            id = "seni_budaya",
            name = "Seni & Budaya",
            shortDesc = "Seni rupa, musik tradisi & apresiasi karya",
            category = SubjectCategory.CREATIVE,
            accentHex = 0xFF9333EA,
            suggestedTopics = listOf(
                "Prinsip Dasar Seni Rupa",
                "Musik Tradisional Nusantara",
                "Unsur Tari & Koreografi",
                "Kritik & Apresiasi Seni"
            )
        )
    )
}
