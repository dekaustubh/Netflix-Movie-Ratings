package com.ratingbubble.presentation.setup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratingbubble.R
import com.ratingbubble.core.config.DebugConfig
import com.ratingbubble.presentation.overlay.BubbleOverlayActions
import com.ratingbubble.presentation.overlay.BubbleOverlayService
import com.ratingbubble.presentation.theme.AppColors
import com.ratingbubble.presentation.theme.AppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderSetupScreen()
    }

    override fun onResume() {
        super.onResume()
        renderSetupScreen()
    }

    private fun renderSetupScreen() {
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

    LaunchedEffect(Unit) {
        hasOverlay.value = Settings.canDrawOverlays(context)
        hasAccessibility.value = isAccessibilityEnabled(context)
    }

    val allGranted = hasOverlay.value && hasAccessibility.value

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppColors.BackgroundDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        Brush.radialGradient(listOf(AppColors.Gold, AppColors.GoldDeep)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("★", fontSize = 42.sp, color = AppColors.DarkPrimary)
            }

            Spacer(Modifier.height(20.dp))

            Text(
                stringResource(R.string.app_name),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.setup_subtitle),
                fontSize = 14.sp,
                color = AppColors.TextMuted
            )

            Spacer(Modifier.height(40.dp))

            if (allGranted) {
                AllSetCard()
            } else {
                Text(
                    stringResource(R.string.setup_permissions_needed),
                    color = AppColors.TextCaption,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            PermissionCard(
                icon = Icons.Outlined.Layers,
                title = stringResource(R.string.setup_permission_overlay_title),
                description = stringResource(R.string.setup_permission_overlay_description),
                granted = hasOverlay.value,
                buttonLabel = stringResource(R.string.setup_permission_overlay_button),
                onGrant = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    activity.startActivity(intent)
                }
            )

            Spacer(Modifier.height(12.dp))

            PermissionCard(
                icon = Icons.Outlined.Accessibility,
                title = stringResource(R.string.setup_permission_accessibility_title),
                description = stringResource(R.string.setup_permission_accessibility_description),
                granted = hasAccessibility.value,
                buttonLabel = stringResource(R.string.setup_permission_accessibility_button),
                onGrant = {
                    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            )

            Spacer(Modifier.height(32.dp))

            HowItWorksSection()

            Spacer(Modifier.height(24.dp))

            OutlinedButton(
                onClick = {
                    val intent = Intent(context, BubbleOverlayService::class.java).apply {
                        action = BubbleOverlayActions.ACTION_SHOW_BUBBLE
                        putExtra(BubbleOverlayActions.EXTRA_TITLE, DebugConfig.TEST_TITLE)
                        putExtra(BubbleOverlayActions.EXTRA_YEAR, DebugConfig.TEST_YEAR)
                    }
                    context.startService(intent)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Gold),
                border = BorderStroke(1.dp, AppColors.Border)
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.setup_test_bubble), fontSize = 13.sp)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                stringResource(R.string.setup_footer),
                color = AppColors.TextFaint,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    onGrant: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (granted) AppColors.SuccessSurface else AppColors.Surface,
        border = BorderStroke(
            1.dp,
            if (granted) AppColors.SuccessBorder else AppColors.BorderMuted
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
                        if (granted) AppColors.SuccessSurfaceLight else AppColors.SurfaceDark,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (granted) AppColors.Success else AppColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (granted) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            tint = AppColors.Success,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(description, color = AppColors.TextSubtle, fontSize = 12.sp)
            }

            if (!granted) {
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onGrant,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Gold,
                        contentColor = AppColors.DarkPrimary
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
private fun AllSetCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AppColors.SuccessSurface,
        border = BorderStroke(1.dp, AppColors.SuccessBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🎉", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    stringResource(R.string.setup_all_set_title),
                    color = AppColors.Success,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    stringResource(R.string.setup_all_set_description),
                    color = AppColors.TextMuted,
                    fontSize = 13.sp
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun HowItWorksSection() {
    val steps = listOf(
        Triple("1", R.string.setup_step1_title, R.string.setup_step1_description),
        Triple("2", R.string.setup_step2_title, R.string.setup_step2_description),
        Triple("3", R.string.setup_step3_title, R.string.setup_step3_description),
        Triple("4", R.string.setup_step4_title, R.string.setup_step4_description)
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.setup_how_it_works),
            color = AppColors.TextFaint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(12.dp))

        steps.forEachIndexed { index, (num, titleRes, descRes) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(AppColors.SurfaceMuted, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(num, color = AppColors.Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        stringResource(titleRes),
                        color = AppColors.TextSecondary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    Text(stringResource(descRes), color = AppColors.TextDim, fontSize = 12.sp)
                }
            }
            if (index < steps.lastIndex) Spacer(Modifier.height(10.dp))
        }
    }
}
