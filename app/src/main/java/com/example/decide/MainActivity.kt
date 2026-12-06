package com.example.decide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.decide.data.DecisionStore
import com.example.decide.decision.Decision
import com.example.decide.decision.ShowDecisionScreen
import com.example.decide.home.ShowHomeScreen
import com.example.decide.ui.theme.AppTheme
import com.example.decide.ui.theme.DecideTheme
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val decisionStore by lazy { DecisionStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val systemInDarkTheme = isSystemInDarkTheme()
            var selectedTheme by rememberSaveable {
                mutableStateOf(
                    if (systemInDarkTheme) AppTheme.DARK else AppTheme.LIGHT,
                )
            }

            DecideTheme(appTheme = selectedTheme) {
                ShowDecideApp(
                    decisionStore = decisionStore,
                    selectedTheme = selectedTheme,
                    onThemeSelected = { selectedTheme = it },
                )
            }
        }
    }
}

@Composable
private fun ShowDecideApp(
    decisionStore: DecisionStore,
    selectedTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
) {
    val persistedDecisions by decisionStore.decisions.collectAsStateWithLifecycle(
        initialValue = null,
    )
    var decisionTitle by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (persistedDecisions == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val decisions = persistedDecisions!!
    val selectedDecision = decisionTitle?.let { title ->
        decisions.firstOrNull { it.title == title } ?: Decision(title)
    }

    if (decisionTitle == null) {
        ShowHomeScreen(
            decisions = decisions.map(Decision::title),
            onTitleSubmitted = { title ->
                val formattedTitle = title.toTitleCase()
                decisionTitle = formattedTitle
                scope.launch {
                    decisionStore.ensureDecision(formattedTitle)
                }
            },
            onDecisionSelected = { title ->
                decisionTitle = title
            },
            onDecisionDeleted = { title ->
                scope.launch {
                    decisionStore.delete(title)
                }
            },
            selectedTheme = selectedTheme,
            onThemeSelected = onThemeSelected,
        )
    } else {
        val title = decisionTitle!!
        ShowDecisionScreen(
            title = title,
            initialDecision = selectedDecision ?: Decision(title),
            onBack = { decisionTitle = null },
            onDecisionChanged = { decision ->
                scope.launch {
                    decisionStore.upsert(decision)
                }
            },
        )
    }
}

private fun String.toTitleCase(): String {
    return lowercase(Locale.getDefault())
        .split(Regex("\\s+"))
        .joinToString(" ") { word ->
            word.replaceFirstChar { character -> character.titlecase() }
        }
}
