package ua.chnu.campustix.viewmodel

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ua.chnu.campustix.data.settings.AppSettingsRepository
import ua.chnu.campustix.domain.auth.CheckAuthorizedUseCase
import ua.chnu.campustix.domain.onboarding.CompleteOnboardingUseCase
import ua.chnu.campustix.domain.onboarding.ResetOnboardingUseCase
import ua.chnu.campustix.domain.settings.ChangeThemeUseCase
import ua.chnu.campustix.domain.settings.ObservePreferencesUseCase
import ua.chnu.campustix.domain.settings.ThemeMode
import ua.chnu.campustix.fakes.StubAuthRepository
import ua.chnu.campustix.presentation.onboarding.OnboardingAction
import ua.chnu.campustix.presentation.onboarding.OnboardingEvent
import ua.chnu.campustix.presentation.onboarding.OnboardingViewModel
import ua.chnu.campustix.presentation.settings.SettingsAction
import ua.chnu.campustix.presentation.settings.SettingsEvent
import ua.chnu.campustix.presentation.settings.SettingsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsAndOnboardingViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // MapSettings = settings in memory instead of SharedPreferences / a file
    private val settings = AppSettingsRepository(MapSettings())

    private fun settingsViewModel() = SettingsViewModel(
        ObservePreferencesUseCase(settings),
        ChangeThemeUseCase(settings),
        ResetOnboardingUseCase(settings),
    )

    private fun onboardingViewModel(authorized: Boolean) = OnboardingViewModel(
        CompleteOnboardingUseCase(settings),
        CheckAuthorizedUseCase(StubAuthRepository(authorized)),
    )

    // ---- SettingsViewModel ----

    @Test
    fun settings_startsWithSavedTheme() {
        settings.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, settingsViewModel().state.value.themeMode)
    }

    @Test
    fun settings_selectedThemeIsSavedAndShown() {
        val vm = settingsViewModel()

        vm.onAction(SettingsAction.OnThemeSelected(ThemeMode.LIGHT))

        assertEquals(ThemeMode.LIGHT, vm.state.value.themeMode)
        assertEquals(ThemeMode.LIGHT, settings.preferences.value.themeMode)
    }

    @Test
    fun settings_showOnboardingResetsFlagAndNavigates() = runTest {
        settings.setOnboardingCompleted(true)
        val vm = settingsViewModel()

        vm.onAction(SettingsAction.OnShowOnboardingClick)

        assertFalse(settings.preferences.value.onboardingCompleted)
        assertEquals(SettingsEvent.NavigateToOnboarding, vm.events.first())
    }

    @Test
    fun settings_backNavigatesBack() = runTest {
        val vm = settingsViewModel()

        vm.onAction(SettingsAction.OnBackClick)

        assertEquals(SettingsEvent.NavigateBack, vm.events.first())
    }

    // ---- OnboardingViewModel ----

    @Test
    fun onboarding_nextOnMiddlePageScrollsFurther() = runTest {
        val vm = onboardingViewModel(authorized = false)

        vm.onAction(OnboardingAction.OnPageChanged(1))
        vm.onAction(OnboardingAction.OnNextClick)

        assertEquals(1, vm.state.value.currentPage)
        assertEquals(OnboardingEvent.ScrollToPage(2), vm.events.first())
        assertFalse(settings.preferences.value.onboardingCompleted)
    }

    @Test
    fun onboarding_nextOnLastPageFinishesAndGoesToSignIn() = runTest {
        val vm = onboardingViewModel(authorized = false)

        vm.onAction(OnboardingAction.OnPageChanged(vm.state.value.pages.lastIndex))
        assertTrue(vm.state.value.isLastPage)
        vm.onAction(OnboardingAction.OnNextClick)

        assertEquals(OnboardingEvent.NavigateToAuth, vm.events.first())
        assertTrue(settings.preferences.value.onboardingCompleted)
    }

    @Test
    fun onboarding_skipBySignedInUserGoesHome() = runTest {
        val vm = onboardingViewModel(authorized = true)

        vm.onAction(OnboardingAction.OnSkipClick)

        assertEquals(OnboardingEvent.NavigateToHome, vm.events.first())
        assertTrue(settings.preferences.value.onboardingCompleted)
    }
}
