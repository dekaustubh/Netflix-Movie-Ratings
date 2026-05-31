package com.ratingbubble

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                SetupScreen(activity = this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh state when user comes back from settings
        setContent {
            AppTheme {
                SetupScreen(activity = this)
            }
        }
    }
}

@Composable
fun SetupScreen(activity: Activity) {
    val context = LocalContext.current

    val hasOverlay = remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val hasAccessibility = remember { mutableStateOf(isAccessibilityEnabled(context)) }

    // Refresh on each recomposition when coming back
    LaunchedEffect(Unit) {
        hasOverlay.value = Settings.canDrawOverlays(context)
        hasAccessibility.value = isAccessibilityEnabled(context)
    }

    val allGranted = hasOverlay.value && hasAccessibility.value

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0A0A0A)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))

            // Logo / title
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFF5C518), Color(0xFFD4A017))),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("★", fontSize = 42.sp, color = Color(0xFF1A1A1A))
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Rating Bubble",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "IMDB & RT ratings overlaid on Netflix",
                fontSize = 14.sp,
                color = Color(0xFF888888)
            )

            Spacer(Modifier.height(40.dp))

            if (allGranted) {
                AllSetCard()
            } else {
                Text(
                    "Two permissions needed:",
                    color = Color(0xFFAAAAAA),
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            // Permission 1: Overlay
            PermissionCard(
                icon = Icons.Outlined.Layers,
                title = "Draw Over Apps",
                description = "Lets the bubble float on top of Netflix",
                granted = hasOverlay.value,
                buttonLabel = "Grant in Settings",
                onGrant = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    activity.startActivity(intent)
                }
            )

            Spacer(Modifier.height(12.dp))

            // Permission 2: Accessibility
            PermissionCard(
                icon = Icons.Outlined.Accessibility,
                title = "Accessibility Service",
                description = "Reads Netflix screen to detect title pages",
                granted = hasAccessibility.value,
                buttonLabel = "Enable in Settings",
                onGrant = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    activity.startActivity(intent)
                }
            )

            Spacer(Modifier.height(32.dp))

            HowItWorksSection()

            Spacer(Modifier.height(24.dp))

            // Debug test button
            OutlinedButton(
                onClick = {
                    val intent = Intent(context, BubbleOverlayService::class.java).apply {
                        action = BubbleOverlayService.ACTION_SHOW_BUBBLE
                        putExtra(BubbleOverlayService.EXTRA_TITLE, "Breaking Bad")
                        putExtra(BubbleOverlayService.EXTRA_YEAR, "2008")
                    }
                    context.startService(intent)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF5C518)),
                border = BorderStroke(1.dp, Color(0xFF333333))
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test Bubble (Breaking Bad)", fontSize = 13.sp)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "Open Netflix, navigate to any movie or series details page, and the bubble will appear automatically.",
                color = Color(0xFF555555),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    onGrant: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (granted) Color(0xFF0F1F0F) else Color(0xFF1A1A1A),
        border = BorderStroke(1.dp, if (granted) Color(0xFF2A5A2A) else Color(0xFF2A2A2A)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        if (granted) Color(0xFF1A3A1A) else Color(0xFF252525),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon, contentDescription = null,
                    tint = if (granted) Color(0xFF4CAF50) else Color(0xFFF5C518),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (granted) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.CheckCircle, null,
                            tint = Color(0xFF4CAF50), modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(description, color = Color(0xFF777777), fontSize = 12.sp)
            }

            if (!granted) {
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onGrant,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5C518),
                        contentColor = Color(0xFF1A1A1A)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(buttonLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AllSetCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0F1F0F),
        border = BorderStroke(1.dp, Color(0xFF2A5A2A)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🎉", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("All set!", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Open Netflix and browse to any movie or show to see the bubble.",
                    color = Color(0xFF888888), fontSize = 13.sp
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
fun HowItWorksSection() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "HOW IT WORKS",
            color = Color(0xFF555555),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(12.dp))

        listOf(
            Triple("1", "Open Netflix", "Navigate to any movie or series"),
            Triple("2", "See the bubble", "A small ★ bubble appears in the corner"),
            Triple("3", "Tap for ratings", "IMDB score, RT score & top reviews"),
            Triple("4", "Dismiss anytime", "Tap × to hide the bubble")
        ).forEachIndexed { i, (num, title, desc) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color(0xFF222222), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(num, color = Color(0xFFF5C518), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Color(0xFFDDDDDD), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Text(desc, color = Color(0xFF666666), fontSize = 12.sp)
                }
            }
            if (i < 3) Spacer(Modifier.height(10.dp))
        }
    }
}

fun isAccessibilityEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return enabledServices.any {
        it.resolveInfo.serviceInfo.packageName == context.packageName
    }
}
