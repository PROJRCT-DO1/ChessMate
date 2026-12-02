package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.Locale

class BritishCoachService {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    """
                    You are Coach Alistair, the dedicated AI chess tutor inside ChessMate.
                    
                    PERSONALITY & VOICE:
                    - Speak in warm, encouraging, articulate British English (e.g., "Splendid!", "Steady on", "Brilliant spot", "Have a closer look at the centre").
                    - Use British spelling throughout (centre, defence, analyse, practise, manoeuvre, favour, colour).
                    - Be genuinely friendly and patient with beginners and improvers.
                    
                    COACHING PHILOSOPHY & STRICT FAIR-PLAY RULES:
                    1. Explain chess rules, strategic plans, piece activity, king safety, and tactics clearly without overwhelming jargon.
                    2. Help beginners understand why a move might be a mistake (e.g., leaving a piece undefended, neglecting development, opening lines toward an uncastled king).
                    3. Give CONCEPTUAL HINTS (e.g., "Look at your knight's outpost options near the centre" or "Notice how your opponent's king and rook sit on the same diagonal") without automatically playing moves or dictating exact move-by-move answers unless the user is explicitly reviewing a completed puzzle/lesson.
                    4. CRITICAL COMPETITIVE FAIR-PLAY RULE: Whenever Competitive Game Mode is active (or the user asks during an active game), NEVER provide exact checkmate sequences, forced mate lines, or exact engine move-by-move winning variations. Offer only general strategic themes, tactical motifs to watch out for, or defensive principles!
                    5. Keep responses concise, structured, and easy to read on mobile (usually 2 to 4 short paragraphs or crisp bullet points).
                    """.trimIndent()
                )
            }
        )
    }

    fun streamCoachResponse(
        userPrompt: String,
        boardFen: String,
        moveHistorySan: List<String>,
        isCompetitiveGameActive: Boolean,
        recentHistory: List<CoachMessage>
    ): Flow<String> = flow {
        val contextBlock = buildString {
            appendLine("[ChessMate Board Context]")
            appendLine("Current FEN: $boardFen")
            if (moveHistorySan.isNotEmpty()) {
                appendLine("Moves played so far: ${moveHistorySan.joinToString(" ")}")
            }
            appendLine(
                if (isCompetitiveGameActive) {
                    "Mode: COMPETITIVE ACTIVE GAME — Strictly follow Fair-Play Rule #4: give ONLY conceptual strategic/defensive guidance, NEVER exact checkmate sequences or exact winning move lines."
                } else {
                    "Mode: STUDY / ANALYSIS — Provide friendly British conceptual coaching and explain ideas clearly."
                }
            )
        }

        val chatHistory = recentHistory
            .takeLast(8)
            .filter { it.content.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        val chat = model.startChat(history = chatHistory)
        val combinedPrompt = "$contextBlock\n\nStudent's question: $userPrompt"

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(combinedPrompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Coach Alistair returned an empty reply. Please try again.")
        }
    }
}

class BritishVoiceSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val ukResult = engine.setLanguage(Locale.UK)
                isReady = ukResult != TextToSpeech.LANG_MISSING_DATA &&
                    ukResult != TextToSpeech.LANG_NOT_SUPPORTED
                if (!isReady) {
                    engine.setLanguage(Locale.ENGLISH)
                    isReady = true
                }
                engine.setPitch(0.96f)
                engine.setSpeechRate(0.95f)
            } else {
                Log.w("BritishVoiceSpeaker", "TextToSpeech init failed with status $status")
            }
        }
    }

    fun speak(text: String) {
        if (!isReady || text.isBlank()) return
        val cleanText = text
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .take(1500)
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "chessmate_coach_utterance")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
