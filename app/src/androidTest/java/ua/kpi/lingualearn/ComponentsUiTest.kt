package ua.kpi.lingualearn

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.lingualearn.ui.components.EmptyState
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.theme.LinguaTheme

/** UI-тест компонентів Compose. */
@RunWith(AndroidJUnit4::class)
class ComponentsUiTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun emptyStateShowsTexts() {
        rule.setContent {
            LinguaTheme { EmptyState(Icons.Filled.Bookmarks, "Словник порожній", "Додайте слова") }
        }
        rule.onNodeWithText("Словник порожній").assertIsDisplayed()
        rule.onNodeWithText("Додайте слова").assertIsDisplayed()
    }

    @Test
    fun levelBadgeShowsLevel() {
        rule.setContent { LinguaTheme { LevelBadge("B1") } }
        rule.onNodeWithText("B1").assertIsDisplayed()
    }
}
