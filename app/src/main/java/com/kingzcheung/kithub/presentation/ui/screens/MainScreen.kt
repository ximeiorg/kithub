package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Explore
import androidx.compose.material.icons.twotone.Home
import androidx.compose.material.icons.twotone.Notifications
import androidx.compose.material.icons.twotone.Person
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.NotificationThread
import com.kingzcheung.kithub.presentation.ui.components.glassBar
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.viewmodel.NotificationsBadgeViewModel
import com.kyant.backdrop.backdrops.layerBackdrop

sealed class BottomNavItem(
    val route: String,
    val titleKey: String,
    val icon: ImageVector
) {
    object Home : BottomNavItem("home", "home", Icons.TwoTone.Home)
    object Notifications : BottomNavItem("notifications", "notifications", Icons.TwoTone.Notifications)
    object Explore : BottomNavItem("explore", "explore", Icons.TwoTone.Explore)
    object Profile : BottomNavItem("profile", "profile", Icons.TwoTone.Person)
    object Settings : BottomNavItem("settings", "settings", Icons.TwoTone.Settings)
}

@Composable
fun MainScreen(
    navController: NavHostController = rememberNavController(),
    onNavigateToRepository: (String, String) -> Unit,
    onNavigateToUser: (String) -> Unit,
    onNavigateToIssue: (String, String, Int) -> Unit,
    onNavigateToPullRequest: (String, String, Int) -> Unit,
    onNavigateToSubject: (NotificationThread) -> Unit,
    onLogout: () -> Unit
) {
    val navItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Notifications,
        BottomNavItem.Explore,
        BottomNavItem.Profile
    )
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // 底栏通知角标：回前台 + 离开通知 tab 时刷新未读数
    val badgeViewModel: NotificationsBadgeViewModel = hiltViewModel()
    val badgeState by badgeViewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, badgeViewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            badgeViewModel.refresh()
        }
    }
    LaunchedEffect(currentRoute) {
        if (currentRoute != BottomNavItem.Notifications.route) badgeViewModel.refresh()
    }
    
    val shouldShowBottomBar = currentRoute in navItems.map { it.route }
    
    // 只记录导航内容；玻璃底栏在录制层之外采样，避免自引用循环
    val navBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    
    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(navBackdrop)
        ) {
            composable(BottomNavItem.Home.route) {
                HomeScreen(
                    onNavigateToRepository = onNavigateToRepository,
                    onNavigateToUser = onNavigateToUser,
                    onNavigateToIssues = { navController.navigate("issues") },
                    onNavigateToPullRequests = { navController.navigate("prs") },
                    onNavigateToSearch = { navController.navigate("search") }
                )
            }
            composable("search") {
                SearchScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRepository = onNavigateToRepository,
                    onNavigateToUser = onNavigateToUser,
                    onNavigateToIssue = onNavigateToIssue
                )
            }
            composable(BottomNavItem.Notifications.route) {
                NotificationsScreen(onNavigateToSubject = onNavigateToSubject)
            }
            composable(BottomNavItem.Explore.route) {
                ExploreScreen(
                    onNavigateToUser = onNavigateToUser,
                    onNavigateToRepository = onNavigateToRepository
                )
            }
            composable(BottomNavItem.Profile.route) {
                ProfileScreen(
                    onNavigateToUser = onNavigateToUser,
                    onNavigateToRepository = onNavigateToRepository,
                    onNavigateToRepos = { navController.navigate("user_repos") },
                    onNavigateToOrgs = { navController.navigate("user_orgs") },
                    onNavigateToStarred = { navController.navigate("user_starred") },
                    onNavigateToSettings = { navController.navigate("settings") }
                )
            }
            composable("user_repos") {
                UserReposListScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRepository = onNavigateToRepository
                )
            }
            composable("user_orgs") {
                UserOrgsListScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToUser = onNavigateToUser
                )
            }
            composable("user_starred") {
                UserStarredReposScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRepository = onNavigateToRepository
                )
            }
            composable(BottomNavItem.Settings.route) {
                SettingsScreen(onLogout = onLogout)
            }
            composable("issues") {
                IssuesListScreen(
                    onNavigateToIssue = onNavigateToIssue
                )
            }
            composable("prs") {
                PullRequestsListScreen(
                    onNavigateToPullRequest = onNavigateToPullRequest
                )
            }
        }

        // 液态玻璃悬浮底栏：内容在条下方滚动，产生折射/模糊效果
        if (shouldShowBottomBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
            ) {
                BottomNavigationBar(
                    items = navItems,
                    currentRoute = currentRoute,
                    backdrop = navBackdrop,
                    badgeCount = badgeState.unreadCount,
                    badgeOverflow = badgeState.overflow,
                    onItemClick = { item ->
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationRoute ?: "home") {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    backdrop: com.kyant.backdrop.Backdrop?,
    badgeCount: Int = 0,
    badgeOverflow: Boolean = false,
    onItemClick: (BottomNavItem) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .glassBar(
                backdrop = backdrop,
                shape = { RoundedCornerShape(28.dp) },
                tint = MaterialTheme.colorScheme.surface,
                tintAlpha = 0.55f
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route

                BottomNavItemView(
                    item = item,
                    isSelected = isSelected,
                    onClick = { onItemClick(item) },
                    badgeCount = if (item == BottomNavItem.Notifications) badgeCount else 0,
                    badgeOverflow = badgeOverflow,
                    context = context,
                    strings = strings
                )
            }
        }
    }
}

@Composable
fun BottomNavItemView(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    badgeOverflow: Boolean = false,
    context: android.content.Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    val title = when (item.titleKey) {
        "home" -> strings.getHome(context)
        "notifications" -> strings.getNotifications(context)
        "explore" -> strings.getExplore(context)
        "profile" -> strings.getProfile(context)
        "settings" -> strings.getSettings(context)
        else -> item.titleKey
    }
    
    val transition = updateTransition(
        targetState = isSelected,
        label = "navItemTransition"
    )
    
    val iconColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200) },
        label = "iconColor"
    ) { selected ->
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    val backgroundColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200) },
        label = "bgColor"
    ) { selected ->
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else Color.Transparent
    }
    
    val contentAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200) },
        label = "contentAlpha"
    ) { selected ->
        if (selected) 1f else 0.7f
    }
    
    val scale by transition.animateFloat(
        transitionSpec = { spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ) },
        label = "scale"
    ) { selected ->
        if (selected) 1.05f else 1f
    }
    
    Box(
        modifier = Modifier
            .scale(scale)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable { onClick() }
            .height(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
                .alpha(contentAlpha)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Icon(
                    imageVector = item.icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )

                // 未读角标：图标右上角小圆泡
                if (badgeCount > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-6).dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (badgeOverflow) "50+" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(animationSpec = tween(200)) + 
                        expandHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            expandFrom = Alignment.Start
                        ),
                exit = fadeOut(animationSpec = tween(200)) + 
                       shrinkHorizontally(
                           animationSpec = spring(
                               dampingRatio = Spring.DampingRatioMediumBouncy,
                               stiffness = Spring.StiffnessLow
                           ),
                           shrinkTowards = Alignment.End
                       )
            ) {
                Row {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = iconColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

