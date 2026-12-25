package com.novusvision.atlas

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText

@RunWith(AndroidJUnit4::class)
class LauncherFlowTests {
    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun test1_portraitHomeAndNavigationRender() {
        activityRule.scenario.onActivity { activity ->
            assert(activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        }
        onView(withContentDescription("quick_controls")).check(matches(isDisplayed()))
        onView(withId(R.id.search_input)).check(matches(isDisplayed()))
        onView(withId(R.id.apps_grid)).check(matches(isDisplayed()))
        onView(withContentDescription("store_button")).check(matches(isDisplayed()))
        onView(withContentDescription("notifications_button")).check(matches(isDisplayed()))
        onView(withContentDescription("settings_button")).check(matches(isDisplayed()))
    }

    @Test
    fun test2_storeButtonStartsStoreIntent() {
        Intents.init()
        try {
            onView(withContentDescription("store_button")).perform(click())
            intended(hasAction(Intent.ACTION_VIEW))
        } finally {
            Intents.release()
        }
    }

    @Test
    fun test3_userStyleStressSearchFiltersAndQuickControls() {
        onView(withId(R.id.search_input)).perform(replaceText("novus_test_no_app_7391"), closeSoftKeyboard())
        onView(withText("No matching apps")).check(matches(isDisplayed()))
        onView(withId(R.id.search_input)).perform(replaceText(""), closeSoftKeyboard())
        onView(withContentDescription("category_games")).perform(click())
        onView(withContentDescription("category_all")).perform(click())
        onView(withContentDescription("quick_controls")).perform(click())
        onView(withText("Quick controls")).check(matches(isDisplayed()))
        androidx.test.espresso.Espresso.pressBack()
        onView(withContentDescription("filter_button")).perform(click())
        onView(withText("Refresh app list")).check(matches(isDisplayed()))
        androidx.test.espresso.Espresso.pressBack()
        onView(withContentDescription("more_options")).perform(click())
        onView(withText("Refresh apps")).check(matches(isDisplayed()))
        androidx.test.espresso.Espresso.pressBack()
        onView(withContentDescription("dock_library_button")).perform(click())
        onView(withContentDescription("home_button")).perform(click())
        onView(withContentDescription("store_button")).check(matches(isDisplayed()))
    }
}
