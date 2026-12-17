package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.BakiRepository
import com.example.ui.BakiViewModel
import com.example.ui.CustomerDetailScreen
import com.example.ui.DashboardScreen
import com.example.ui.theme.BakiKhataTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CUSTOMER_DETAIL = "customer_detail/{customerId}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      BakiKhataTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose {
      Firebase.auth.removeAuthStateListener(listener)
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedBakiApp(
        currentUserId = uid,
        userEmail = user.email,
      )
    }
  }
}

@Composable
private fun AuthenticatedBakiApp(
  currentUserId: String,
  userEmail: String?,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: BakiViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        BakiViewModel(
          repository = BakiRepository(db),
          currentUserId = currentUserId,
        )
      }
    },
  )

  val navController = rememberNavController()

  NavHost(
    navController = navController,
    startDestination = ROUTE_DASHBOARD,
  ) {
    composable(ROUTE_DASHBOARD) {
      DashboardScreen(
        viewModel = viewModel,
        userEmail = userEmail,
        onCustomerClick = { customerId ->
          navController.navigate("customer_detail/$customerId")
        },
        onSignOut = {
          signOut(credentialManager = credentialManager, scope = scope)
        },
      )
    }

    composable(
      route = ROUTE_CUSTOMER_DETAIL,
      arguments = listOf(navArgument("customerId") { type = NavType.StringType }),
    ) { backStackEntry ->
      val customerId = backStackEntry.arguments?.getString("customerId").orEmpty()
      CustomerDetailScreen(
        viewModel = viewModel,
        customerId = customerId,
        onNavigateBack = { navController.popBackStack() },
      )
    }
  }
}
