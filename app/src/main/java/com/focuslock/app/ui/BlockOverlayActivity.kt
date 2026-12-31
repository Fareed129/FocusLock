package com.focuslock.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.BlockDecision
import com.focuslock.app.data.FocusRepository
import com.focuslock.app.ui.theme.AccentAmber
import com.focuslock.app.ui.theme.AccentAmberSoft
import com.focuslock.app.ui.theme.AccentCrimson
import com.focuslock.app.ui.theme.AccentCrimsonSoft
import com.focuslock.app.ui.theme.BackgroundDark
import com.focuslock.app.ui.theme.FocusLockTheme
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.TextPrimary
import com.focuslock.app.ui.theme.TextSecondary

/**
 * Full-screen blocking shield launched immediately on top of a blocked app.
 * Pressing Back or tapping "Return Home" sends the user straight to their home launcher.
 */
class BlockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "This app"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Blocked by your FocusLock schedule"
        val ruleName = intent.getStringExtra(EXTRA_RULE_NAME) ?: "Focus Rule"
        val lockState = FocusRepository.getInstance(this).refreshLockState()

        // Pressing Back always exits to the home screen — never back into the blocked app.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        setContent {
            FocusLockTheme {
                BlockOverlayContent(
                    appName = appName,
                    ruleName = ruleName,
                    reason = reason,
                    isWeeklyLocked = lockState.isLocked,
                    remainingLockText = lockState.formattedRemaining,
                    onGoHome = { goHome() }
                )
            }
        }
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE_NAME = "extra_package_name"
        private const val EXTRA_APP_NAME = "extra_app_name"
        private const val EXTRA_REASON = "extra_reason"
        private const val EXTRA_RULE_NAME = "extra_rule_name"

        fun launch(
            context: Context,
            packageName: String,
            appName: String,
            decision: BlockDecision
        ) {
            val intent = Intent(context, BlockOverlayActivity::class.java).apply {
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_APP_NAME, appName)
                putExtra(EXTRA_REASON, decision.reason)
                putExtra(EXTRA_RULE_NAME, decision.ruleName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun BlockOverlayContent(
    appName: String,
    ruleName: String,
    reason: String,
    isWeeklyLocked: Boolean,
    remainingLockText: String,
    onGoHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(AccentCrimsonSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = AccentCrimson,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "$appName is blocked",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ruleName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    if (isWeeklyLocked) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = AccentAmberSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(
                                    text = "1-Week Lock · $remainingLockText left",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentAmber
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentCrimson,
                    contentColor = BackgroundDark
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Back to Home",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
