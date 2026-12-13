package com.example.data.ai

import com.example.data.local.TutorMessageEntity
import com.example.model.AiTutorReply
import com.example.model.DifficultyLevel
import com.example.model.GradedAnswer
import com.example.model.QuestionType
import com.example.model.QuizEvaluationResult
import com.example.model.QuizQuestion
import com.example.model.StudySubject
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

class PlaceholderAiStudyRepository : AiStudyRepository {
    override val isLiveGeminiEnabled: Boolean = false

    override suspend fun askTutor(
        subject: StudySubject,
        topic: String,
        userPrompt: String,
        attachedImageUri: String?,
        history: List<TutorMessageEntity>
    ): AiTutorReply {
        delay(450L)
        val effectiveTopic = topic.ifBlank {
            subject.suggestedTopics.firstOrNull() ?: "Konsep Dasar ${subject.name}"
        }
        val lowerPrompt = userPrompt.lowercase()

        val photoSection = if (!attachedImageUri.isNullOrBlank()) {
            """
            |Foto Soal Terlampir:
            |• Lampiran gambar telah diterima sebagai konteks latihan.
            |• Catatan: Analisis gambar soal otomatis menggunakan Gemini multimodal membutuhkan aktivasi Firebase AI Logic. Berikut panduan langkah penyelesaian berbasis topik $effectiveTopic.
            |
            """.trimMargin()
        } else {
            ""
        }

        val responseBody = when {
            "contoh" in lowerPrompt || "soal" in lowerPrompt -> buildExampleResponse(subject, effectiveTopic)
            "ringkas" in lowerPrompt || "rangkum" in lowerPrompt -> buildSummaryResponse(subject, effectiveTopic)
            "langkah" in lowerPrompt || "cara" in lowerPrompt || "rumus" in lowerPrompt -> buildStepByStepResponse(subject, effectiveTopic)
            else -> buildConceptExplanation(subject, effectiveTopic, userPrompt)
        }

        val fullContent = buildString {
            append("[Contoh Respons Sampel • Memerlukan Firebase untuk AI Gemini Langsung]\n\n")
            if (photoSection.isNotEmpty()) {
                append(photoSection)
                append("\n")
            }
            append(responseBody)
            append("\n\nLatihan Singkat: Coba jelaskan kembali inti dari \"$effectiveTopic\" dengan bahasamu sendiri, atau lanjutkan ke Kuis Interaktif untuk menguji penguasaanmu!")
        }

        return AiTutorReply(
            content = fullContent,
            detectedTopic = effectiveTopic,
            suggestedFollowUps = listOf(
                "Berikan contoh soal $effectiveTopic dan pembahasannya",
                "Jelaskan langkah demi langkah dengan bahasa sederhana",
                "Buat ringkasan poin penting $effectiveTopic"
            ),
            isSampleMode = true
        )
    }

    override suspend fun generateQuiz(
        subject: StudySubject,
        topic: String,
        questionType: QuestionType,
        difficulty: DifficultyLevel,
        questionCount: Int
    ): List<QuizQuestion> {
        delay(500L)
        val effectiveTopic = topic.ifBlank {
            subject.suggestedTopics.firstOrNull() ?: "Materi ${subject.name}"
        }
        val pool = getQuestionPool(subject, effectiveTopic, difficulty)

        val mcqPool = pool.filter { it.type == QuestionType.MULTIPLE_CHOICE }
        val essayPool = pool.filter { it.type == QuestionType.ESSAY }

        val selected = when (questionType) {
            QuestionType.MULTIPLE_CHOICE -> {
                buildList {
                    repeat(questionCount) { idx ->
                        val base = mcqPool[idx % mcqPool.size]
                        add(base.copy(id = "q_${idx + 1}", number = idx + 1))
                    }
                }
            }
            QuestionType.ESSAY -> {
                buildList {
                    repeat(questionCount) { idx ->
                        val base = essayPool[idx % essayPool.size]
                        add(base.copy(id = "q_${idx + 1}", number = idx + 1))
                    }
                }
            }
            QuestionType.MIXED -> {
                buildList {
                    repeat(questionCount) { idx ->
                        val useEssay = idx % 2 == 1
                        val source = if (useEssay) essayPool[idx % essayPool.size] else mcqPool[idx % mcqPool.size]
                        add(source.copy(id = "q_${idx + 1}", number = idx + 1))
                    }
                }
            }
        }
        return selected
    }

    override suspend fun gradeQuiz(
        subject: StudySubject,
        topic: String,
        questions: List<QuizQuestion>,
        selectedOptions: Map<String, Int>,
        essayAnswers: Map<String, String>
    ): QuizEvaluationResult {
        delay(450L)
        val graded = questions.map { question ->
            when (question.type) {
                QuestionType.MULTIPLE_CHOICE -> gradeMcqQuestion(question, selectedOptions[question.id])
                QuestionType.ESSAY, QuestionType.MIXED -> gradeEssayQuestion(question, essayAnswers[question.id].orEmpty())
            }
        }

        val totalEarned = graded.sumOf { it.scoreEarned }
        val maxScore = graded.sumOf { it.maxScore }.coerceAtLeast(1)
        val percentage = ((totalEarned.toDouble() / maxScore.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)

        val summary = when {
            percentage >= 85 -> "[Penilaian Sampel] Luar biasa! Penguasaanmu pada ${subject.name} — $topic sudah sangat kuat ($percentage%). Pertahankan konsistensi atau naikkan tingkat kesulitan."
            percentage >= 65 -> "[Penilaian Sampel] Bagus! Pemahaman dasarmu pada $topic sudah terbentuk ($percentage%). Pelajari kembali pembahasan pada nomor yang masih kurang tepat."
            else -> "[Penilaian Sampel] Terus semangat! Skor saat ini $percentage%. Gunakan pembahasan di bawah dan ajukan pertanyaan ke Tutor AI untuk memperdalam konsep $topic."
        }

        return QuizEvaluationResult(
            totalScore = totalEarned,
            maxScore = maxScore,
            percentage = percentage,
            summaryFeedback = summary,
            gradedAnswers = graded
        )
    }

    private fun gradeMcqQuestion(question: QuizQuestion, selectedIndex: Int?): GradedAnswer {
        val correctIndex = question.correctOptionIndex ?: 0
        val isCorrect = selectedIndex != null && selectedIndex == correctIndex
        val score = if (isCorrect) 100 else 0
        val selectedLabel = selectedIndex?.let { idx ->
            question.options.getOrNull(idx)?.let { "${'A' + idx}. $it" }
        } ?: "(Tidak dijawab)"
        val correctLabel = question.options.getOrNull(correctIndex)?.let { "${'A' + correctIndex}. $it" } ?: "-"

        val feedback = if (isCorrect) {
            "Tepat! Pilihan kamu ($selectedLabel) sesuai dengan kunci jawaban."
        } else {
            "Kurang tepat. Kamu memilih $selectedLabel, sedangkan jawaban yang benar adalah $correctLabel."
        }

        return GradedAnswer(
            questionNumber = question.number,
            prompt = question.prompt,
            type = QuestionType.MULTIPLE_CHOICE,
            userAnswerText = selectedLabel,
            selectedOptionIndex = selectedIndex,
            correctOptionIndex = correctIndex,
            options = question.options,
            isCorrect = isCorrect,
            scoreEarned = score,
            maxScore = 100,
            feedback = feedback,
            detailedExplanation = "[Pembahasan Sampel]\n${question.baseExplanation}"
        )
    }

    private fun gradeEssayQuestion(question: QuizQuestion, rawAnswer: String): GradedAnswer {
        val trimmed = rawAnswer.trim()
        if (trimmed.isEmpty()) {
            return GradedAnswer(
                questionNumber = question.number,
                prompt = question.prompt,
                type = QuestionType.ESSAY,
                userAnswerText = "(Belum diisi)",
                isCorrect = false,
                scoreEarned = 0,
                maxScore = 100,
                feedback = "[Penilaian Otomatis Sampel] Jawaban masih kosong. Tuliskan penjelasan dengan menyertakan kata kunci utama materi.",
                detailedExplanation = "[Pembahasan & Contoh Jawaban Ideal]\n${question.sampleIdealAnswer}\n\nCatatan Penilaian: ${question.baseExplanation}"
            )
        }

        val lower = trimmed.lowercase()
        val keywords = question.rubricKeywords
        val matched = keywords.filter { kw -> kw.lowercase() in lower }
        val keywordRatio = if (keywords.isEmpty()) 0.6 else matched.size.toDouble() / keywords.size.toDouble()
        val wordCount = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val lengthBonus = when {
            wordCount >= 18 -> 0.25
            wordCount >= 8 -> 0.15
            else -> 0.05
        }
        val combinedScore = ((keywordRatio * 0.75 + lengthBonus) * 100.0).roundToInt().coerceIn(20, 100)
        val isPassing = combinedScore >= 65

        val missing = keywords.filterNot { kw -> kw.lowercase() in lower }
        val feedback = buildString {
            append("[Penilaian Esai Otomatis Sampel • Skor $combinedScore/100]\n")
            if (matched.isNotEmpty()) {
                append("• Poin kunci yang sudah tercakup: ${matched.joinToString(", ")}.\n")
            }
            if (missing.isNotEmpty()) {
                append("• Poin yang perlu ditambahkan: ${missing.joinToString(", ")}.")
            } else {
                append("• Seluruh konsep kunci berhasil kamu jelaskan dengan runtut!")
            }
        }

        val explanation = buildString {
            append("[Pembahasan & Contoh Jawaban Ideal]\n")
            append(question.sampleIdealAnswer)
            append("\n\nPenjelasan Konsep:\n")
            append(question.baseExplanation)
        }

        return GradedAnswer(
            questionNumber = question.number,
            prompt = question.prompt,
            type = QuestionType.ESSAY,
            userAnswerText = trimmed,
            isCorrect = isPassing,
            scoreEarned = combinedScore,
            maxScore = 100,
            feedback = feedback,
            detailedExplanation = explanation
        )
    }

    private fun buildConceptExplanation(subject: StudySubject, topic: String, userPrompt: String): String {
        return """
            |Topik: $topic (${subject.name})
            |Pertanyaanmu: "$userPrompt"
            |
            |1. Gambaran Inti Konsep
            |Dalam mata pelajaran ${subject.name}, topik "$topic" berfokus pada keterkaitan antara prinsip dasar, pola sebab-akibat, dan penerapannya dalam soal kontekstual.
            |
            |2. Poin Penting yang Wajib Dipahami
            |• Identifikasi kata kunci atau besaran utama yang diketahui pada masalah.
            |• Hubungkan konsep $topic dengan prinsip umum pada bab ${subject.shortDesc.lowercase()}.
            |• Cek kembali satuan, struktur logika, atau bukti pendukung sebelum menarik kesimpulan.
            |
            |3. Strategi Belajar Aktif
            |Gunakan prinsip Feynman: coba tuliskan ulang definisi $topic dalam 2 kalimat sederhana, lalu uji dengan 3–5 soal kuis bertahap.
        """.trimMargin()
    }

    private fun buildExampleResponse(subject: StudySubject, topic: String): String {
        val samplePool = getQuestionPool(subject, topic, DifficultyLevel.MEDIUM)
        val mcq = samplePool.firstOrNull { it.type == QuestionType.MULTIPLE_CHOICE }
        return if (mcq != null) {
            val answerLetter = mcq.correctOptionIndex?.let { 'A' + it } ?: 'A'
            val answerText = mcq.correctOptionIndex?.let { mcq.options.getOrNull(it) } ?: ""
            """
                |Contoh Soal Latihan — $topic (${subject.name}):
                |
                |Soal:
                |${mcq.prompt}
                |
                |Kunci Jawaban: $answerLetter. $answerText
                |
                |Pembahasan:
                |${mcq.baseExplanation}
            """.trimMargin()
        } else {
            buildConceptExplanation(subject, topic, "Contoh soal $topic")
        }
    }

    private fun buildSummaryResponse(subject: StudySubject, topic: String): String {
        return """
            |Ringkasan Cepat — $topic (${subject.name}):
            |
            |• Definisi Utama: $topic merupakan bagian penting dari ${subject.name} (${subject.shortDesc}).
            |• Fokus Penguasaan: Pahami konsep dasar, kenali pola soal yang sering muncul, dan hindari kekeliruan membaca syarat/kondisi soal.
            |• Target Kuis: Usahakan mencapai skor >= 70% untuk meraih tingkat penguasaan Mahir pada topik ini.
        """.trimMargin()
    }

    private fun buildStepByStepResponse(subject: StudySubject, topic: String): String {
        return """
            |Langkah Sistematis Mempelajari $topic (${subject.name}):
            |
            |Langkah 1 — Pahami Konsep Dasar
            |Mulailah dari definisi inti dan alasan mengapa konsep $topic digunakan.
            |
            |Langkah 2 — Uraikan Masalah
            |Pisahkan informasi yang diketahui, apa yang ditanyakan, dan aturan/prinsip ${subject.name} yang berlaku.
            |
            |Langkah 3 — Eksekusi & Verifikasi
            |Susun jawaban secara bertahap dan cek kembali apakah hasilnya logis serta menjawab pertanyaan inti.
        """.trimMargin()
    }

    private fun getQuestionPool(
        subject: StudySubject,
        topic: String,
        difficulty: DifficultyLevel
    ): List<QuizQuestion> {
        val curated = curatedBank[subject.id]
        if (curated != null) {
            return curated
        }
        return buildDynamicQuestions(subject, topic, difficulty)
    }

    private fun buildDynamicQuestions(
        subject: StudySubject,
        topic: String,
        difficulty: DifficultyLevel
    ): List<QuizQuestion> {
        val diffLabel = difficulty.label
        return listOf(
            QuizQuestion(
                id = "dyn_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel • $diffLabel] Dalam mempelajari $topic pada mata pelajaran ${subject.name}, langkah pertama yang paling efektif sebelum menyelesaikan soal kompleks adalah...",
                options = listOf(
                    "Mengidentifikasi konsep inti dan informasi yang diketahui pada soal",
                    "Langsung menghafal angka jawaban tanpa memahami prosesnya",
                    "Melewatkan definisi dasar dan menebak pola jawaban",
                    "Mengabaikan konteks pertanyaan yang diminta"
                ),
                correctOptionIndex = 0,
                baseExplanation = "Memahami konsep inti dan memetakan informasi yang diketahui memastikan penyelesaian soal $topic berjalan terarah dan terhindar dari kesalahan membaca konteks."
            ),
            QuizQuestion(
                id = "dyn_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel • $diffLabel] Mengapa pemahaman konsep pada topik $topic lebih penting daripada sekadar menghafal contoh soal?",
                options = listOf(
                    "Karena variasi soal baru menuntut penerapan prinsip dasar secara fleksibel",
                    "Karena hafalan hanya boleh digunakan pada ujian lisan",
                    "Karena soal ujian tidak pernah berkaitan dengan konsep dasar",
                    "Karena definisi konsep selalu berubah setiap minggu"
                ),
                correctOptionIndex = 0,
                baseExplanation = "Penguasaan konsep memungkinkan siswa beradaptasi dengan variasi pertanyaan baru pada mata pelajaran ${subject.name}, bukan hanya soal yang persis sama."
            ),
            QuizQuestion(
                id = "dyn_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai • $diffLabel] Jelaskan pengertian utama dari topik \"$topic\" dalam ${subject.name} beserta satu contoh penerapannya dalam kehidupan sehari-hari!",
                rubricKeywords = listOf("konsep", "contoh", "penerapan", topic.split(" ").firstOrNull() ?: subject.name),
                sampleIdealAnswer = "Topik $topic dalam ${subject.name} membahas prinsip dasar mengenai bagaimana suatu fenomena atau aturan bekerja secara sistematis. Contoh penerapannya terlihat saat kita menganalisis situasi nyata dengan prinsip ${subject.name} untuk mengambil keputusan yang tepat.",
                baseExplanation = "Penilaian esai melihat kejelasan definisi konsep $topic, hubungan sebab-akibat, serta relevansi contoh penerapan yang diberikan."
            ),
            QuizQuestion(
                id = "dyn_4",
                number = 4,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai • $diffLabel] Apa kesalahan yang paling sering terjadi saat mengerjakan soal tentang $topic, dan bagaimana cara menghindarinya?",
                rubricKeywords = listOf("kesalahan", "teliti", "konsep", "langkah"),
                sampleIdealAnswer = "Kesalahan umum meliputi kurang teliti membaca informasi yang diketahui serta terburu-buru menggunakan rumus/aturan tanpa mengecek syaratnya. Cara menghindarinya adalah menuliskan langkah analisis secara runtut dan memeriksa ulang hasil akhir.",
                baseExplanation = "Jawaban yang baik mengidentifikasi sumber kekeliruan konseptual maupun teknis, serta menyertakan langkah verifikasi."
            )
        )
    }

    private val curatedBank: Map<String, List<QuizQuestion>> = mapOf(
        "matematika" to listOf(
            QuizQuestion(
                id = "mat_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Akar-akar dari persamaan kuadrat x² - 5x + 6 = 0 adalah...",
                options = listOf("x = 2 dan x = 3", "x = -2 dan x = -3", "x = 1 dan x = 6", "x = -1 dan x = 6"),
                correctOptionIndex = 0,
                baseExplanation = "Faktorkan x² - 5x + 6 = 0 menjadi (x - 2)(x - 3) = 0, karena (-2) + (-3) = -5 dan (-2) × (-3) = 6. Maka x = 2 atau x = 3."
            ),
            QuizQuestion(
                id = "mat_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Jika sin θ = 1/2 dan θ berada di kuadran I, berapakah nilai cos θ?",
                options = listOf("1/2", "(1/2)√2", "(1/2)√3", "1"),
                correctOptionIndex = 2,
                baseExplanation = "sin θ = 1/2 di kuadran I berarti θ = 30°. Nilai cos 30° = (1/2)√3. Bisa juga memakai identitas sin²θ + cos²θ = 1."
            ),
            QuizQuestion(
                id = "mat_3",
                number = 3,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Turunan pertama dari fungsi f(x) = 3x² + 4x - 7 adalah...",
                options = listOf("6x + 4", "3x + 4", "6x - 7", "x³ + 2x²"),
                correctOptionIndex = 0,
                baseExplanation = "Dengan aturan pangkat d/dx(axⁿ) = n·axⁿ⁻¹, turunan 3x² adalah 6x, turunan 4x adalah 4, dan turunan konstanta -7 adalah 0. Jadi f'(x) = 6x + 4."
            ),
            QuizQuestion(
                id = "mat_4",
                number = 4,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan bagaimana cara menentukan jenis akar persamaan kuadrat ax² + bx + c = 0 menggunakan nilai diskriminan (D = b² - 4ac)!",
                rubricKeywords = listOf("diskriminan", "real", "sama", "imajiner"),
                sampleIdealAnswer = "Nilai diskriminan D = b² - 4ac menentukan jenis akar persamaan kuadrat: jika D > 0 maka memiliki dua akar real berbeda; jika D = 0 memiliki dua akar real yang sama (kembar); dan jika D < 0 tidak memiliki akar real (akarnya imajiner/kompleks).",
                baseExplanation = "Diskriminan berada di dalam tanda akar pada rumus ABC: x = (-b ± √D) / 2a, sehingga tanda dari D langsung menentukan sifat akar-akarnya."
            ),
            QuizQuestion(
                id = "mat_5",
                number = 5,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Sebuah dadu dilempar satu kali. Jelaskan langkah menghitung peluang munculnya mata dadu bilangan prima!",
                rubricKeywords = listOf("ruang sampel", "prima", "6", "1/2"),
                sampleIdealAnswer = "Ruang sampel pelemparan satu dadu adalah {1, 2, 3, 4, 5, 6} sehingga n(S) = 6. Kejadian muncul bilangan prima adalah {2, 3, 5} dengan n(A) = 3. Peluangnya P(A) = n(A)/n(S) = 3/6 = 1/2.",
                baseExplanation = "Ingat bahwa 1 bukan bilangan prima. Bilangan prima pada dadu bersisi enam hanyalah 2, 3, dan 5."
            )
        ),
        "fisika" to listOf(
            QuizQuestion(
                id = "fis_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Sebuah benda bermassa 4 kg diberi gaya total 20 N. Percepatan benda tersebut sesuai Hukum II Newton adalah...",
                options = listOf("5 m/s²", "80 m/s²", "0,2 m/s²", "16 m/s²"),
                correctOptionIndex = 0,
                baseExplanation = "Berdasarkan Hukum II Newton, ΣF = m · a, sehingga a = ΣF / m = 20 N / 4 kg = 5 m/s²."
            ),
            QuizQuestion(
                id = "fis_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Hukum Ohm menyatakan hubungan antara tegangan (V), arus listrik (I), dan hambatan (R) sebagai...",
                options = listOf("V = I · R", "I = V · R", "R = V · I", "V = R / I"),
                correctOptionIndex = 0,
                baseExplanation = "Menurut Hukum Ohm, kuat arus berbanding lurus dengan tegangan dan berbanding terbalik dengan hambatan: I = V / R atau V = I · R."
            ),
            QuizQuestion(
                id = "fis_3",
                number = 3,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Energi yang dimiliki benda karena posisinya pada ketinggian tertentu disebut...",
                options = listOf("Energi kinetik", "Energi potensial gravitasi", "Energi kalor", "Daya mekanik"),
                correctOptionIndex = 1,
                baseExplanation = "Energi potensial gravitasi (Ep = m · g · h) bergantung pada massa, percepatan gravitasi, dan ketinggian benda dari acuan."
            ),
            QuizQuestion(
                id = "fis_4",
                number = 4,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan perbedaan antara Hukum I Newton (kelembaman) dan Hukum III Newton (aksi-reaksi) beserta contoh masing-masing!",
                rubricKeywords = listOf("kelembaman", "diam", "aksi", "reaksi"),
                sampleIdealAnswer = "Hukum I Newton menyatakan benda akan tetap diam atau bergerak lurus beraturan jika resultan gaya nol (sifat kelembaman), contohnya tubuh terdorong ke depan saat mobil direm mendadak. Hukum III Newton menyatakan setiap gaya aksi menimbulkan gaya reaksi yang sama besar dan berlawanan arah pada benda berbeda, contohnya roket terdorong ke atas saat gas menyembur ke bawah.",
                baseExplanation = "Poin kunci: Hukum I membahas kecenderungan mempertahankan keadaan gerak pada satu benda, sedangkan Hukum III membahas pasangan gaya pada dua benda yang berinteraksi."
            )
        ),
        "kimia" to listOf(
            QuizQuestion(
                id = "kim_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Larutan yang memiliki nilai pH kurang dari 7 pada suhu 25°C bersifat...",
                options = listOf("Asam", "Basa", "Netral", "Amfoter"),
                correctOptionIndex = 0,
                baseExplanation = "Pada skala pH standar (25°C), pH < 7 bersifat asam, pH = 7 netral, dan pH > 7 bersifat basa."
            ),
            QuizQuestion(
                id = "kim_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Ikatan kimia yang terbentuk akibat serah terima elektron antara atom logam dan nonlogam adalah...",
                options = listOf("Ikatan kovalen", "Ikatan ion", "Ikatan hidrogen", "Ikatan logam"),
                correctOptionIndex = 1,
                baseExplanation = "Ikatan ion terjadi karena transfer (serah terima) elektron dari atom logam yang membentuk kation ke atom nonlogam yang membentuk anion."
            ),
            QuizQuestion(
                id = "kim_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan perbedaan utama antara reaksi oksidasi dan reduksi berdasarkan konsep transfer elektron!",
                rubricKeywords = listOf("elektron", "melepas", "menerima", "oksidasi"),
                sampleIdealAnswer = "Oksidasi adalah peristiwa pelepasan elektron oleh suatu spesi sehingga bilangan oksidasinya meningkat, sedangkan reduksi adalah peristiwa penangkapan/penerimaan elektron sehingga bilangan oksidasinya menurun.",
                baseExplanation = "Tips mengingat: OIL RIG (Oxidation Is Loss, Reduction Is Gain of electrons)."
            )
        ),
        "biologi" to listOf(
            QuizQuestion(
                id = "bio_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Organel sel yang berfungsi sebagai pusat penghasil energi (ATP) melalui respirasi seluler adalah...",
                options = listOf("Ribosom", "Mitokondria", "Lisosom", "Badan Golgi"),
                correctOptionIndex = 1,
                baseExplanation = "Mitokondria adalah 'powerhouse of the cell' karena menghasilkan sebagian besar ATP melalui siklus Krebs dan rantai transpor elektron."
            ),
            QuizQuestion(
                id = "bio_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Dalam rantai makanan, organisme autotrof seperti tumbuhan hijau berperan sebagai...",
                options = listOf("Konsumen tingkat I", "Produsen", "Dekomposer", "Konsumen puncak"),
                correctOptionIndex = 1,
                baseExplanation = "Tumbuhan hijau mampu melakukan fotosintesis untuk menghasilkan makanannya sendiri dari bahan anorganik, sehingga berperan sebagai produsen."
            ),
            QuizQuestion(
                id = "bio_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan perbedaan fungsi sel darah merah (eritrosit) dan sel darah putih (leukosit) dalam tubuh manusia!",
                rubricKeywords = listOf("oksigen", "hemoglobin", "infeksi", "imun"),
                sampleIdealAnswer = "Sel darah merah (eritrosit) mengandung hemoglobin yang bertugas mengangkut oksigen dari paru-paru ke seluruh jaringan tubuh, sedangkan sel darah putih (leukosit) berperan dalam sistem imun untuk melawan patogen dan infeksi.",
                baseExplanation = "Eritrosit tidak memiliki inti sel pada manusia dewasa agar kapasitas ruang untuk hemoglobin maksimal, sementara leukosit berinti dan mampu bergerak menuju jaringan yang terinfeksi."
            )
        ),
        "bahasa_indonesia" to listOf(
            QuizQuestion(
                id = "bind_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Manakah penulisan kata baku yang sesuai dengan kaidah EYD/KBBI?",
                options = listOf("Analisa", "Aktifitas", "Analisis", "Praktek"),
                correctOptionIndex = 2,
                baseExplanation = "Kata baku yang benar dalam KBBI adalah 'analisis' (bukan analisa), 'aktivitas' (bukan aktifitas), dan 'praktik' (bukan praktek)."
            ),
            QuizQuestion(
                id = "bind_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Tujuan utama teks eksposisi adalah...",
                options = listOf(
                    "Menghibur pembaca dengan kisah fiksi",
                    "Memaparkan informasi dan argumen logis untuk menambah pengetahuan pembaca",
                    "Menggambarkan objek secara panca indra tanpa argumen",
                    "Menceritakan kronologi pengalaman pribadi"
                ),
                correctOptionIndex = 1,
                baseExplanation = "Teks eksposisi bertujuan menjelaskan gagasan atau informasi secara objektif yang diperkuat fakta dan argumen logis."
            ),
            QuizQuestion(
                id = "bind_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Sebutkan dan jelaskan minimal tiga syarat agar sebuah kalimat disebut sebagai kalimat efektif!",
                rubricKeywords = listOf("subjek", "predikat", "hemat", "jelas"),
                sampleIdealAnswer = "Syarat kalimat efektif antara lain: (1) Kesepadanan struktur (memiliki subjek dan predikat yang jelas), (2) Kehematan kata (tidak memakai kata berulang atau mubazir), dan (3) Kelogisan serta kejelasan makna sehingga tidak menimbulkan tafsir ganda.",
                baseExplanation = "Kalimat efektif harus mudah dipahami pembaca dengan tepat sesuai maksud penulis, tanpa pemborosan kata ataupun ambiguitas."
            )
        ),
        "bahasa_inggris" to listOf(
            QuizQuestion(
                id = "bing_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Choose the correct verb form: 'She ___ to the library every Tuesday afternoon.'",
                options = listOf("go", "goes", "going", "gone"),
                correctOptionIndex = 1,
                baseExplanation = "Penanda waktu 'every Tuesday afternoon' menunjukkan kebiasaan (Simple Present Tense). Karena subjeknya orang ketiga tunggal ('She'), kata kerja mendapat akhiran -es menjadi 'goes'."
            ),
            QuizQuestion(
                id = "bing_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] What is the passive voice of: 'The students completed the science project'?",
                options = listOf(
                    "The science project was completed by the students",
                    "The science project is completed by the students",
                    "The science project were completed by the students",
                    "The students were completed the science project"
                ),
                correctOptionIndex = 0,
                baseExplanation = "Kalimat aktif memakai Simple Past ('completed'). Bentuk pasifnya adalah 'was/were + V3'. Karena 'the science project' tunggal, digunakan 'was completed'."
            ),
            QuizQuestion(
                id = "bing_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan perbedaan penggunaan Simple Past Tense dan Present Perfect Tense dalam bahasa Inggris, lengkap dengan satu contoh kalimat masing-masing!",
                rubricKeywords = listOf("lampau", "waktu", "have", "has"),
                sampleIdealAnswer = "Simple Past Tense digunakan untuk kejadian yang sudah selesai pada waktu lampau yang spesifik (contoh: 'I visited Bali last year'). Present Perfect Tense (have/has + V3) digunakan untuk kejadian yang waktu pastinya tidak disebut atau masih berdampak hingga sekarang (contoh: 'I have finished my homework').",
                baseExplanation = "Perhatikan penanda waktu spesifik seperti 'yesterday' atau 'last year' untuk Simple Past, sedangkan Present Perfect fokus pada hasil atau pengalaman hingga saat ini."
            )
        ),
        "sejarah" to listOf(
            QuizQuestion(
                id = "sej_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Naskah Proklamasi Kemerdekaan Indonesia pada 17 Agustus 1945 diketik oleh...",
                options = listOf("Sayuti Melik", "Sukarni", "Ahmad Soebardjo", "Wikana"),
                correctOptionIndex = 0,
                baseExplanation = "Konsep naskah proklamasi ditulis tangan oleh Soekarno lalu diketik ulang secara rapi oleh Sayuti Melik dengan beberapa penyempurnaan redaksi."
            ),
            QuizQuestion(
                id = "sej_2",
                number = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Organisasi pergerakan nasional modern pertama yang berdiri pada 20 Mei 1908 adalah...",
                options = listOf("Sarekat Islam", "Budi Utomo", "Indische Partij", "Perhimpunan Indonesia"),
                correctOptionIndex = 1,
                baseExplanation = "Budi Utomo didirikan pada 20 Mei 1908 oleh Dr. Sutomo dan para pelajar STOVIA, yang kini diperingati sebagai Hari Kebangkitan Nasional."
            ),
            QuizQuestion(
                id = "sej_3",
                number = 3,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan makna penting peristiwa Rengasdengklok menjelang Proklamasi Kemerdekaan Indonesia!",
                rubricKeywords = listOf("golongan muda", "soekarno", "hatta", "jepang"),
                sampleIdealAnswer = "Peristiwa Rengasdengklok terjadi ketika golongan muda membawa Soekarno dan Hatta ke luar Jakarta agar terhindar dari pengaruh Jepang dan segera memproklamasikan kemerdekaan atas usaha bangsa Indonesia sendiri, bukan sebagai hadiah dari Jepang.",
                baseExplanation = "Perbedaan pendapat antara golongan muda (ingin segera proklamasi) dan golongan tua (menunggu rapat PPKI) akhirnya mencapai titik temu berkat jaminan Ahmad Soebardjo."
            )
        ),
        "geografi" to listOf(
            QuizQuestion(
                id = "geo_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Lapisan atmosfer tempat terjadinya berbagai peristiwa cuaca seperti hujan, awan, dan angin adalah...",
                options = listOf("Stratosfer", "Troposfer", "Mesosfer", "Termosfer"),
                correctOptionIndex = 1,
                baseExplanation = "Troposfer adalah lapisan atmosfer paling bawah (0–12 km) yang mengandung uap air terbanyak sehingga menjadi lokasi terbentuknya awan, hujan, dan angin."
            ),
            QuizQuestion(
                id = "geo_2",
                number = 2,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan mengapa Indonesia rawan mengalami gempa bumi tektonik dan letusan gunung api!",
                rubricKeywords = listOf("lempeng", "pertemuan", "cincin api", "subduksi"),
                sampleIdealAnswer = "Indonesia terletak pada pertemuan tiga lempeng tektonik aktif dunia (Indo-Australia, Eurasia, dan Pasifik) serta berada di jalur Cincin Api Pasifik. Proses tumbukan dan subduksi antar lempeng memicu gempa tektonik serta pembentukan deretan gunung api aktif.",
                baseExplanation = "Posisi geologis Indonesia di batas lempeng konvergen menghasilkan aktivitas magmatisme dan pelepasan energi tektonik yang tinggi."
            )
        ),
        "ekonomi" to listOf(
            QuizQuestion(
                id = "eko_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Menurut hukum permintaan, apabila harga suatu barang naik (ceteris paribus), maka jumlah barang yang diminta akan...",
                options = listOf("Meningkat", "Menurun", "Tetap sama", "Tidak terpengaruh"),
                correctOptionIndex = 1,
                baseExplanation = "Hukum permintaan menyatakan hubungan berbanding terbalik antara harga dan jumlah barang yang diminta (dengan asumsi faktor lain tetap/ceteris paribus)."
            ),
            QuizQuestion(
                id = "eko_2",
                number = 2,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Tuliskan persamaan dasar akuntansi dan jelaskan arti masing-masing komponennya!",
                rubricKeywords = listOf("aset", "liabilitas", "ekuitas", "harta"),
                sampleIdealAnswer = "Persamaan dasar akuntansi adalah Aset (Harta) = Liabilitas (Utang) + Ekuitas (Modal). Aset merupakan sumber daya yang dimiliki perusahaan, liabilitas adalah kewajiban kepada pihak lain, dan ekuitas adalah hak pemilik atas aset setelah dikurangi utang.",
                baseExplanation = "Prinsip keseimbangan ini memastikan setiap transaksi keuangan selalu mencatat sumber perolehan aset secara akurat."
            )
        ),
        "informatika" to listOf(
            QuizQuestion(
                id = "inf_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Struktur data yang bekerja dengan prinsip LIFO (Last In, First Out) adalah...",
                options = listOf("Queue", "Stack", "Array", "Linked List"),
                correctOptionIndex = 1,
                baseExplanation = "Stack (tumpukan) bekerja dengan prinsip LIFO: elemen yang terakhir dimasukkan (push) akan menjadi elemen pertama yang diambil keluar (pop)."
            ),
            QuizQuestion(
                id = "inf_2",
                number = 2,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan perbedaan antara algoritma percabangan (conditional) dan perulangan (looping) beserta contoh penggunaannya!",
                rubricKeywords = listOf("kondisi", "keputusan", "berulang", "syarat"),
                sampleIdealAnswer = "Percabangan (if/else) memilih alur eksekusi berdasarkan terpenuhi atau tidaknya suatu kondisi, misalnya menentukan kelulusan nilai >= 75. Perulangan (for/while) menjalankan blok instruksi secara berulang selama syarat tertentu terpenuhi, misalnya menjumlahkan seluruh angka dalam daftar.",
                baseExplanation = "Percabangan dan perulangan merupakan dua struktur kontrol inti yang membentuk logika program."
            )
        ),
        "ppkn" to listOf(
            QuizQuestion(
                id = "ppkn_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Kedudukan Pancasila sebagai sumber dari segala sumber hukum negara Indonesia menegaskan fungsinya sebagai...",
                options = listOf("Dasar negara", "Adat istiadat daerah", "Peraturan teknis", "Kebijakan sementara"),
                correctOptionIndex = 0,
                baseExplanation = "Sebagai dasar negara (Grundnorm), Pancasila menjadi landasan filosofis dan sumber bagi seluruh peraturan perundang-undangan di Indonesia."
            ),
            QuizQuestion(
                id = "ppkn_2",
                number = 2,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan mengapa hak dan kewajiban warga negara harus dilaksanakan secara seimbang dalam kehidupan bermasyarakat!",
                rubricKeywords = listOf("hak", "kewajiban", "seimbang", "harmoni"),
                sampleIdealAnswer = "Pelaksanaan hak harus diimbangi dengan pemenuhan kewajiban agar tercipta ketertiban dan keadilan sosial. Jika setiap orang hanya menuntut hak tanpa menjalankan kewajiban, hak orang lain dapat terganggu dan kehidupan bermasyarakat tidak berjalan harmonis.",
                baseExplanation = "Keseimbangan hak dan kewajiban mencerminkan nilai keadilan sosial serta tanggung jawab warga negara terhadap sesama dan negara."
            )
        ),
        "seni_budaya" to listOf(
            QuizQuestion(
                id = "sb_1",
                number = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                prompt = "[Sampel] Pengulangan unsur visual seperti garis, bentuk, atau warna secara teratur dalam karya seni rupa disebut prinsip...",
                options = listOf("Irama (Ritme)", "Kontras", "Proporsi", "Perspektif"),
                correctOptionIndex = 0,
                baseExplanation = "Irama atau ritme dalam seni rupa muncul melalui pengulangan unsur-unsur visual secara teratur atau bervariasi sehingga menciptakan kesan gerak."
            ),
            QuizQuestion(
                id = "sb_2",
                number = 2,
                type = QuestionType.ESSAY,
                prompt = "[Sampel Esai] Jelaskan tiga unsur utama dalam seni tari (wiraga, wirama, dan wirasa) secara singkat!",
                rubricKeywords = listOf("gerak", "musik", "ekspresi", "wiraga"),
                sampleIdealAnswer = "Wiraga adalah kemampuan penguasaan gerak tubuh penari; wirama adalah kesesuaian gerak dengan tempo atau iringan musik; dan wirasa adalah penghayatan serta ekspresi penari untuk menyampaikan makna tarian kepada penonton.",
                baseExplanation = "Ketiga unsur tersebut saling melengkapi sehingga tarian terlihat hidup, teratur, dan komunikatif."
            )
        )
    )
}
