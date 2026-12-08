package com.example.alumni_connect_ai_redesign.feature.community.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.community.di.CommunityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedScreenRoute
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedViewModel
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CreatePostScreenRoute
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CreatePostViewModel
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CreatePostViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadScreenRoute
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadViewModel
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadViewModelFactory

/** مفتاح العلامة اللي شاشة الإنشاء بتسيبه عشان التغذية تعيد التحميل. */
const val COMMUNITY_POST_PUBLISHED_KEY = "community_post_published"

/**
 * تسجيل شاشتَي المجتمع: التغذية (٢٣ و٢٤) وإنشاء منشور (٢٥).
 *
 * بعد النشر، شاشة الإنشاء بتحط علامة في `savedStateHandle` بتاع التغذية وبترجع،
 * والتغذية بتعيد تحميل أول صفحة لما تلاقي العلامة.
 */
fun NavGraphBuilder.communityDestination(
    navController: NavController,
    dependencies: CommunityFeatureDependencies
) {
    composable(AppRoutes.COMMUNITY) { backStackEntry ->
        val factory = remember(dependencies) {
            CommunityFeedViewModelFactory(
                communityRepository = dependencies.communityRepository
            )
        }
        val viewModel: CommunityFeedViewModel = viewModel(factory = factory)

        val published by backStackEntry.savedStateHandle
            .getStateFlow(COMMUNITY_POST_PUBLISHED_KEY, false)
            .collectAsState()

        LaunchedEffect(published) {
            if (published) {
                backStackEntry.savedStateHandle[COMMUNITY_POST_PUBLISHED_KEY] = false
                viewModel.refresh()
            }
        }

        CommunityFeedScreenRoute(
            viewModel = viewModel,
            onOpenCreatePost = { navController.navigate(AppRoutes.CREATE_POST) },
            // "تعليق" تحت أي منشور بيفتح خيطه (الإطار ٢٦).
            onOpenThread = { postId -> navController.navigate(AppRoutes.thread(postId)) },
            onOpenOpportunity = { id -> navController.navigate(AppRoutes.opportunityDetail(id)) },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}

/**
 * خيط المنشور (٢٦ و٢٧) — المسار `community/{postId}/thread`.
 *
 * الرجوع بيرجّع للتغذية زي ما هي (من غير إعادة تحميل)، والخيط بياخد معرّف
 * المنشور من الوسيط ويحمّل بياناته من المستودع.
 */
fun NavGraphBuilder.threadDestination(
    navController: NavController,
    dependencies: CommunityFeatureDependencies
) {
    composable(
        route = AppRoutes.THREAD,
        arguments = listOf(
            navArgument(AppRoutes.THREAD_POST_ID_ARG) { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val postId = backStackEntry.arguments
            ?.getString(AppRoutes.THREAD_POST_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, postId) {
            ThreadViewModelFactory(
                postId = postId,
                commentRepository = dependencies.commentRepository,
                communityRepository = dependencies.communityRepository
            )
        }
        val viewModel: ThreadViewModel = viewModel(factory = factory)

        ThreadScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}

fun NavGraphBuilder.createPostDestination(
    navController: NavController,
    dependencies: CommunityFeatureDependencies
) {
    composable(AppRoutes.CREATE_POST) {
        val factory = remember(dependencies) {
            CreatePostViewModelFactory(
                communityRepository = dependencies.communityRepository
            )
        }
        val viewModel: CreatePostViewModel = viewModel(factory = factory)

        CreatePostScreenRoute(
            viewModel = viewModel,
            onClose = { navController.navigateUp() },
            onPublished = {
                navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.set(COMMUNITY_POST_PUBLISHED_KEY, true)
                navController.navigateUp()
            }
        )
    }
}
