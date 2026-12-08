package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.game.Mistake
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.components.Confetti
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.GlossyPill
import com.regina.quizisland.ui.components.MarkBadge
import com.regina.quizisland.ui.components.ProgressBar
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.bubble
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type

/**
 * "Learn From Mistakes": opened from a result screen. Lists every question the
 * player got wrong with their answer, the right answer and the fact behind it,
 * then lets them practise those questions again. Practice earns no gems and
 * changes no progress. Shown over the result in place, so the result (and the
 * gems it banked) is never rebuilt.
 */
@Composable
fun MistakeReview(
    mistakes: List<Mistake>,
    accent: Color,
    background: @Composable () -> Unit,
    onClose: () -> Unit,
) {
    // null: the list; otherwise the questions being practised.
    var practice by remember { mutableStateOf<List<Mistake>?>(null) }
    var round by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().consumeTaps()) {
        background()
        val current = practice
        if (current == null) {
            BackHandler(onBack = onClose)
            MistakeList(mistakes, accent, onPractice = { round++; practice = mistakes }, onClose = onClose)
        } else {
            BackHandler { practice = null }
            key(round) {
                PracticeRound(
                    questions = current,
                    accent = accent,
                    onAgain = { stillWrong -> round++; practice = stillWrong },
                    onList = { practice = null },
                    onClose = onClose,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ the list

@Composable
private fun MistakeList(mistakes: List<Mistake>, accent: Color, onPractice: () -> Unit, onClose: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
                CloseCircle(onClick = onClose)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt("📖", TextStyle(fontSize = 40.sp))
                FitText("Learn From Mistakes", Type.display(28f, Palette.gold), outline = Palette.plumDeep,
                    outlineWidth = 2.dp)
                val count = if (mistakes.size == 1) "1 question" else "${mistakes.size} questions"
                Txt("$count to learn again. Read each one, then try them again!",
                    Type.bold(15f, Color.White.copy(alpha = 0.92f)), align = TextAlign.Center)
            }
            mistakes.forEach { MistakeCard(it, accent) }
            Spacer(Modifier.height(4.dp))
            GlossyPill("Try Them Again", "🔁", Palette.pillPink, w, big = true, onClick = onPractice)
            GlossyPill("Back to Results", "⭐️", Palette.pillBlue, w, onClick = onClose)
        }
    }
}

@Composable
private fun MistakeCard(m: Mistake, accent: Color) {
    val q = m.question
    Column(
        Modifier.fillMaxWidth().bubble(Color.White, 22.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Txt("Question ${m.number}", Type.bold(13f, Palette.inkSoft))
        Txt(q.prompt, Type.bold(18f).copy(lineHeight = 24.sp))
        when {
            m.timedOut -> AnswerLine(false, "Your answer", "⏱ Time ran out")
            m.picked != null -> AnswerLine(false, "Your answer", q.options[m.picked])
        }
        AnswerLine(true, "Correct answer", q.options[q.correctIndex])
        q.explanation?.let { fact ->
            Row(
                Modifier.fillMaxWidth().background(Palette.didYouKnow, RoundedCornerShape(14.dp)).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Txt("💡", TextStyle(fontSize = 18.sp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Txt("Did you know?", Type.bold(14f, accent))
                    Txt(fact, Type.medium(15f).copy(lineHeight = 21.sp))
                }
            }
        }
    }
}

/** A green (right) or red (their pick) line with a ✓ / ✕ badge. */
@Composable
private fun AnswerLine(correct: Boolean, label: String, text: String) {
    val ring = if (correct) Palette.correct else Palette.incorrect
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().background(ring.copy(alpha = 0.12f), shape).border(2.dp, ring, shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MarkBadge(correct, 26.dp)
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Txt(label, Type.bold(12f, if (correct) Color(0xFF1E8A3A) else Color(0xFFC62F3C)))
            Txt(text, Type.bold(16f))
        }
    }
}

// ------------------------------------------------------------------ practice

/** The missed questions again, on the normal quiz layout. No gems, no hints, no saving. */
@Composable
private fun PracticeRound(
    questions: List<Mistake>,
    accent: Color,
    onAgain: (List<Mistake>) -> Unit,
    onList: () -> Unit,
    onClose: () -> Unit,
) {
    val app = LocalApp.current
    val view = LocalView.current
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var stillWrong by remember { mutableStateOf<List<Mistake>>(emptyList()) }
    var finished by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    if (finished) {
        PracticeDone(questions.size, stillWrong, onAgain = { onAgain(stillWrong) }, onList = onList, onClose = onClose)
        return
    }
    val m = questions[index]
    val q = m.question
    val last = index == questions.lastIndex

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(44.dp).padding(start = 16.dp), contentAlignment = Alignment.CenterStart) {
            CloseCircle(onClick = onList)
        }
        QuizPlayfield(
            topBarHeight = 46.dp,
            index = index,
            question = q,
            hasAnswered = selected != null,
            selected = selected,
            eliminated = emptySet(),
            onSelect = { i ->
                if (selected == null) {
                    selected = i
                    if (q.isCorrect(i)) {
                        app.sound.correct(); Haptics.success(view)
                    } else {
                        app.sound.wrong(); Haptics.tap(view)
                        stillWrong = stillWrong + m
                    }
                }
            },
            onCorrectCentre = {},
            topBar = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt("🔁  Try Again", Type.bold(16f, Color.White), Modifier.weight(1f))
                        Txt("${index + 1}/${questions.size}", Type.bold(15f, Color.White))
                    }
                    ProgressBar(index / questions.size.toFloat())
                }
            },
            strip = {
                val fact = q.explanation
                when {
                    selected != null && fact != null -> ExplanationCard(fact, accent) { expanded = true }
                    selected == null -> Row(
                        Modifier.fillMaxSize().background(Palette.didYouKnow, RoundedCornerShape(16.dp))
                            .border(2.dp, Palette.star.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Txt("🧠", TextStyle(fontSize = 17.sp))
                        FitText("Practice time: no gems, no pressure. You can do it!", Type.medium(13f),
                            Modifier.weight(1f), maxLines = 2, minScale = 0.7f, align = TextAlign.Start)
                    }
                }
            },
            nextLabel = if (last) "See How I Did" else "Next",
            onNext = {
                expanded = false
                if (last) finished = true else { index += 1; selected = null }
            },
        )
    }
    if (expanded) q.explanation?.let { ExplanationSheet(it, accent) { expanded = false } }
}

@Composable
private fun PracticeDone(total: Int, stillWrong: List<Mistake>, onAgain: () -> Unit, onList: () -> Unit, onClose: () -> Unit) {
    val fixed = total - stillWrong.size
    val allFixed = stillWrong.isEmpty()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Txt(if (allFixed) "🌟" else "💪", TextStyle(fontSize = 72.sp))
            FitText(if (allFixed) "You Learned Them All!" else "You fixed $fixed of $total!",
                Type.display(30f, Palette.gold), outline = Palette.plumDeep, outlineWidth = 2.dp)
            Txt(
                if (allFixed) "Brilliant! Every one of those questions is right now."
                else "Great effort! Read the tricky ones once more, then try again.",
                Type.bold(16f, Color.White.copy(alpha = 0.92f)), align = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            if (!allFixed) {
                val label = if (stillWrong.size == 1) "Try the Tricky One Again" else "Try the Tricky Ones Again"
                GlossyPill(label, "🔁", Palette.pillPink, w, big = true, onClick = onAgain)
                GlossyPill("Read the Answers", "📖", Palette.pillOrange, w, onClick = onList)
            }
            GlossyPill("Back to Results", "⭐️", Palette.pillBlue, w, big = allFixed, onClick = onClose)
        }
        if (allFixed) Confetti(key = total)
    }
}
