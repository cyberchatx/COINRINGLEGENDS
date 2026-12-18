package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.UploadRequest
import com.example.util.PermissionStatusSnapshot
import com.example.util.SeasonalIconManager
import com.example.util.UpdateCheckStatus
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsOnboardingSheet(
    permissions: PermissionStatusSnapshot,
    onGrantAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.permissions_onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.permissions_onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))

            PermissionRowCard(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.perm_notifications_title),
                description = stringResource(R.string.perm_notifications_desc),
                granted = permissions.notificationsGranted,
                statusText = if (permissions.notificationsGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.LocationOn,
                title = stringResource(R.string.perm_location_title),
                description = stringResource(R.string.perm_location_desc),
                granted = permissions.locationGranted,
                statusText = if (permissions.locationGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.CameraAlt,
                title = stringResource(R.string.perm_camera_title),
                description = stringResource(R.string.perm_camera_desc),
                granted = permissions.cameraGranted,
                statusText = if (permissions.cameraGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.UploadFile,
                title = stringResource(R.string.perm_uploads_title),
                description = stringResource(R.string.perm_uploads_desc),
                granted = true,
                statusText = stringResource(R.string.permissions_status_system_picker),
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onGrantAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("onboarding_grant_all_button"),
            ) {
                Text(text = stringResource(R.string.permissions_grant_all))
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_later_button"),
            ) {
                Text(text = stringResource(R.string.permissions_later))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsCenterSheet(
    permissions: PermissionStatusSnapshot,
    isChristmasSeason: Boolean,
    websiteAlertsEnabled: Boolean,
    isCheckingUpdates: Boolean,
    lastCheckTimeMillis: Long,
    lastUpdateStatus: UpdateCheckStatus?,
    onToggleWebsiteAlerts: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSendTestNotification: () -> Unit,
    onClearCache: () -> Unit,
    onReloadHome: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.permissions_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Seasonal App Icon Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Image(
                        painter = painterResource(id = SeasonalIconManager.currentLogoRes()),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.seasonal_icon_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                if (isChristmasSeason) {
                                    R.string.seasonal_icon_christmas
                                } else {
                                    R.string.seasonal_icon_standard
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Website Update Notification Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (websiteAlertsEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = if (websiteAlertsEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.perm_website_updates_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.perm_website_updates_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = websiteAlertsEnabled,
                            onCheckedChange = onToggleWebsiteAlerts,
                            modifier = Modifier.testTag("website_alerts_switch"),
                        )
                    }

                    if (lastCheckTimeMillis > 0L) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val formatted = DateFormat.getDateTimeInstance(
                            DateFormat.SHORT,
                            DateFormat.SHORT,
                        ).format(Date(lastCheckTimeMillis))
                        Text(
                            text = stringResource(R.string.update_last_checked, formatted),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (lastUpdateStatus != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val statusText = when (lastUpdateStatus) {
                            UpdateCheckStatus.UPDATED -> stringResource(R.string.update_status_updated)
                            UpdateCheckStatus.NO_CHANGE -> stringResource(R.string.update_status_no_change)
                            UpdateCheckStatus.BASELINE_SAVED -> stringResource(R.string.update_status_baseline)
                            UpdateCheckStatus.OFFLINE_OR_ERROR -> stringResource(R.string.update_status_error)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lastUpdateStatus == UpdateCheckStatus.UPDATED) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCheckUpdatesNow,
                        enabled = !isCheckingUpdates,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_updates_now_button"),
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.update_status_checking))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.action_check_updates_now))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PermissionRowCard(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.perm_notifications_title),
                description = stringResource(R.string.perm_notifications_desc),
                granted = permissions.notificationsGranted,
                statusText = if (permissions.notificationsGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
                actionLabel = if (permissions.notificationsGranted) {
                    stringResource(R.string.permissions_open_settings)
                } else {
                    stringResource(R.string.permissions_grant)
                },
                onAction = if (permissions.notificationsGranted) {
                    onOpenNotificationSettings
                } else {
                    onRequestNotifications
                },
                actionTestTag = "perm_notifications_action",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.LocationOn,
                title = stringResource(R.string.perm_location_title),
                description = stringResource(R.string.perm_location_desc),
                granted = permissions.locationGranted,
                statusText = if (permissions.locationGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
                actionLabel = if (permissions.locationGranted) {
                    stringResource(R.string.permissions_open_settings)
                } else {
                    stringResource(R.string.permissions_grant)
                },
                onAction = if (permissions.locationGranted) onOpenSettings else onRequestLocation,
                actionTestTag = "perm_location_action",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.CameraAlt,
                title = stringResource(R.string.perm_camera_title),
                description = stringResource(R.string.perm_camera_desc),
                granted = permissions.cameraGranted,
                statusText = if (permissions.cameraGranted) {
                    stringResource(R.string.permissions_status_granted)
                } else {
                    stringResource(R.string.permissions_status_pending)
                },
                actionLabel = if (permissions.cameraGranted) {
                    stringResource(R.string.permissions_open_settings)
                } else {
                    stringResource(R.string.permissions_grant)
                },
                onAction = if (permissions.cameraGranted) onOpenSettings else onRequestCamera,
                actionTestTag = "perm_camera_action",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionRowCard(
                icon = Icons.Rounded.UploadFile,
                title = stringResource(R.string.perm_uploads_title),
                description = stringResource(R.string.perm_uploads_desc),
                granted = true,
                statusText = stringResource(R.string.permissions_status_system_picker),
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onSendTestNotification,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("test_notification_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_test_notification))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.push_info_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            SheetActionItem(
                icon = Icons.Rounded.Refresh,
                label = stringResource(R.string.action_reload_home),
                onClick = {
                    onReloadHome()
                    onDismiss()
                },
                testTag = "sheet_reload_home",
            )
            SheetActionItem(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.cd_share),
                onClick = {
                    onShare()
                    onDismiss()
                },
                testTag = "sheet_share",
            )
            SheetActionItem(
                icon = Icons.Rounded.OpenInBrowser,
                label = stringResource(R.string.cd_open_browser),
                onClick = {
                    onOpenInBrowser()
                    onDismiss()
                },
                testTag = "sheet_open_browser",
            )
            SheetActionItem(
                icon = Icons.Rounded.DeleteSweep,
                label = stringResource(R.string.action_clear_cache),
                onClick = {
                    onClearCache()
                    onDismiss()
                },
                testTag = "sheet_clear_cache",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadSourceSheet(
    request: UploadRequest,
    onTakePhoto: () -> Unit,
    onPickMedia: () -> Unit,
    onPickDocument: () -> Unit,
    onCancel: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.upload_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.upload_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (request.acceptsImages) {
                UploadOptionCard(
                    icon = Icons.Rounded.CameraAlt,
                    title = stringResource(R.string.upload_camera_title),
                    subtitle = stringResource(R.string.upload_camera_subtitle),
                    onClick = onTakePhoto,
                    testTag = "upload_camera_option",
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            UploadOptionCard(
                icon = Icons.Rounded.PhotoLibrary,
                title = stringResource(R.string.upload_gallery_title),
                subtitle = stringResource(R.string.upload_gallery_subtitle),
                onClick = onPickMedia,
                testTag = "upload_gallery_option",
            )

            if (!request.acceptsMediaOnly) {
                Spacer(modifier = Modifier.height(10.dp))
                UploadOptionCard(
                    icon = Icons.Rounded.Description,
                    title = stringResource(R.string.upload_document_title),
                    subtitle = stringResource(R.string.upload_document_subtitle),
                    onClick = onPickDocument,
                    testTag = "upload_document_option",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("upload_cancel_button"),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    statusText: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (granted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (granted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (granted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = statusText,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (actionLabel != null && onAction != null) {
                    TextButton(
                        onClick = onAction,
                        modifier = if (actionTestTag != null) {
                            Modifier.testTag(actionTestTag)
                        } else {
                            Modifier
                        },
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UploadOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
