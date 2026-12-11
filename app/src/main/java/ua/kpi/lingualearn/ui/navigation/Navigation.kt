package ua.kpi.lingualearn.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.lingualearn.ui.components.appContainer
import ua.kpi.lingualearn.ui.screens.onboarding.OnboardingScreen
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.lingualearn.ui.screens.exercise.ExerciseScreen
import ua.kpi.lingualearn.ui.screens.grammar.GrammarScreen
import ua.kpi.lingualearn.ui.screens.grammar.GrammarTopicScreen
import ua.kpi.lingualearn.ui.screens.home.HomeScreen
import ua.kpi.lingualearn.ui.screens.lesson.LessonDetailScreen
import ua.kpi.lingualearn.ui.screens.lessons.LessonsScreen
import ua.kpi.lingualearn.ui.screens.placement.PlacementScreen
import ua.kpi.lingualearn.ui.screens.profile.ProfileScreen
import ua.kpi.lingualearn.ui.screens.stats.StatsScreen
import ua.kpi.lingualearn.ui.screens.translator.TranslatorScreen
import ua.kpi.lingualearn.ui.screens.words.MyWordsScreen

/**
 * Розділ 2: структура меню. Нижня навігаційна панель містить 5 основних розділів,
 * інші екрани відкриваються поверх них (детальний урок, граматична тема, вправи, тест рівня, профіль).
 */
object Routes {
    const val HOME = "home"
    const val LESSONS = "lessons"
    const val TRANSLATOR = "translator"
    const val WORDS = "words"
    const val STATS = "stats"
    const val PROFILE = "profile"
    const val PLACEMENT = "placement"
    const val LESSON = "lesson/{lessonId}"
    const val EXERCISE = "exercise/{mode}/{id}"
    const val GRAMMAR = "grammar"
    const val GRAMMAR_TOPIC = "grammar/{topicId}"

    fun lesson(id: Long) = "lesson/$id"
    fun lessonExercise(id: Long) = "exercise/lesson/$id"
    fun grammarTopic(id: Long) = "grammar/$id"
    fun grammarExercise(id: Long) = "exercise/grammar/$id"
    const val REVIEW = "exercise/review/0"
    fun exam(unit: Int) = "exercise/exam/$unit"
}

private data class TopLevel(val route: String, val label: String, val icon: ImageVector)

private val topLevel = listOf(
    TopLevel(Routes.HOME, "Головна", Icons.Filled.Home),
    TopLevel(Routes.LESSONS, "Розділи", Icons.Filled.School),
    TopLevel(Routes.TRANSLATOR, "Переклад", Icons.Filled.Translate),
    TopLevel(Routes.WORDS, "Словник", Icons.Filled.Bookmarks),
    TopLevel(Routes.STATS, "Прогрес", Icons.Filled.BarChart),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinguaRoot(navController: NavHostController = rememberNavController()) {
    // При першому запуску замість основного інтерфейсу показуються вітальні екрани.
    val settingsFlow = appContainer().settings.settings
    val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
    var openPlacement by rememberSaveable { mutableStateOf(false) }
    val current = settings ?: return
    if (!current.onboarded) {
        OnboardingScreen(onFinished = { placement -> openPlacement = placement })
        return
    }
    LaunchedEffect(openPlacement) {
        if (openPlacement) {
            navController.navigate(Routes.PLACEMENT)
            openPlacement = false
        }
    }
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val showBottomBar = topLevel.any { it.route == destination?.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevel.forEach { item ->
                        NavigationBarItem(
                            selected = destination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                    onOpenLessons = { navController.navigate(Routes.LESSONS) },
                    onPlacement = { navController.navigate(Routes.PLACEMENT) },
                    onOpenTopic = { navController.navigate(Routes.grammarTopic(it)) },
                    onReview = { navController.navigate(Routes.REVIEW) },
                    onTranslator = { navController.navigate(Routes.TRANSLATOR) },
                    onProfile = { navController.navigate(Routes.PROFILE) },
                )
            }
            composable(Routes.LESSONS) {
                LessonsScreen(
                    onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                    onOpenGrammar = { navController.navigate(Routes.grammarTopic(it)) },
                    onExam = { navController.navigate(Routes.exam(it)) },
                )
            }
            composable(Routes.TRANSLATOR) { TranslatorScreen() }
            composable(Routes.WORDS) {
                MyWordsScreen(onReview = { navController.navigate(Routes.REVIEW) })
            }
            composable(Routes.STATS) {
                StatsScreen(onProfile = { navController.navigate(Routes.PROFILE) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GRAMMAR) {
                GrammarScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTopic = { navController.navigate(Routes.grammarTopic(it)) },
                )
            }
            composable(
                Routes.GRAMMAR_TOPIC,
                arguments = listOf(navArgument("topicId") { type = NavType.LongType }),
            ) {
                GrammarTopicScreen(
                    onBack = { navController.popBackStack() },
                    onStart = { id -> navController.navigate(Routes.grammarExercise(id)) },
                )
            }
            composable(Routes.PLACEMENT) {
                PlacementScreen(onDone = { navController.popBackStack() })
            }
            composable(
                Routes.LESSON,
                arguments = listOf(navArgument("lessonId") { type = NavType.LongType }),
            ) {
                LessonDetailScreen(
                    onBack = { navController.popBackStack() },
                    onStart = { id -> navController.navigate(Routes.lessonExercise(id)) },
                )
            }
            composable(
                Routes.EXERCISE,
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType },
                    navArgument("id") { type = NavType.LongType },
                ),
            ) {
                ExerciseScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}
