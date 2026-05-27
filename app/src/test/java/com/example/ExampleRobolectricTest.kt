package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.viewmodel.PrankViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Prank Call Simulator", appName)
  }

  @Test
  fun `verify phone number formatting to E164`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = PrankViewModel(app)
    
    // Standard RU format starting with 8 should replace with +7
    assertEquals("+79261234567", viewModel.formatPhoneNumberToE164("8 (926) 123-45-67"))
    
    // RU formats starting with +7 should keep +7 and strip brackets/spaces/dashes
    assertEquals("+79261234567", viewModel.formatPhoneNumberToE164("+7 (926) 123-45-67"))
    
    // Clean international numbers should keep prefix
    assertEquals("+14155552671", viewModel.formatPhoneNumberToE164("+1 (415) 555-2671"))
    
    // Messy strings should clean correctly
    assertEquals("+79991112233", viewModel.formatPhoneNumberToE164("8-999-111-22-33"))
  }
}
