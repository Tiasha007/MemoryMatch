package com.example.memorymatch

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.example.memorymatch.activities.LeaderboardActivity
import com.example.memorymatch.activities.LoginActivity
import com.example.memorymatch.adapter.MemoryCardAdapter
import com.example.memorymatch.databinding.ActivityMainBinding
import com.example.memorymatch.factory.GameViewModelFactory
import com.example.memorymatch.model.GameScore
import com.example.memorymatch.repository.GameRepository
import com.example.memorymatch.repository.ScoreRepository
import com.example.memorymatch.viewmodel.GameSound
import com.example.memorymatch.viewmodel.GameViewModel
import com.example.memorymatch.viewmodel.GameUiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var gameViewModel: GameViewModel
    private lateinit var cardAdapter: MemoryCardAdapter

    private val scoreRepository = ScoreRepository()
    private val firebaseAuth = FirebaseAuth.getInstance()

    private var toneGenerator: ToneGenerator? = null

    private var currentLevel = 1
    private var unlockedLevel = 1
    private var scoreSaveStarted = false
    private var failedScreenShown = false

    private val preferences by lazy {
        getSharedPreferences("MemoryMatchLevels", MODE_PRIVATE)
    }

    // Android 13+ notification permission result.
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            Log.d("FCM", "Notification permission granted: $granted")

            if (!granted) {
                Toast.makeText(
                    this,
                    "Notification permission is disabled.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        toneGenerator = ToneGenerator(
            AudioManager.STREAM_MUSIC,
            80
        )

        // Firebase notification setup.
        createNotificationChannel()
        requestNotificationPermission()
        getFCMToken()

        setupViewModel()
        setupRecyclerView()

        loadUnlockedLevel()
        setupLevelButtons()
        setupListeners()
        observeGame()

        val requestedLevel = intent.getIntExtra("start_level", 1)
        startLevel(requestedLevel.coerceIn(1, unlockedLevel))
    }

    // Receive the next level when returning from CelebrationActivity.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        val requestedLevel = intent.getIntExtra("start_level", 1)

        startLevel(requestedLevel.coerceIn(1, unlockedLevel))
    }

    // ------------------------------------------------
    // FIREBASE NOTIFICATION FUNCTIONS
    // ------------------------------------------------

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                "memory_match_notifications",
                "MemoryMatch Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Game updates and announcements"
            }

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permissionGranted =
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!permissionGranted) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    private fun getFCMToken() {

        FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {

                    Log.e(
                        "FCM",
                        "Fetching FCM token failed",
                        task.exception
                    )

                    return@addOnCompleteListener
                }

                val token = task.result

                Log.d("FCM_TOKEN", token)

                Log.d(
                    "FCM",
                    "Firebase notification token generated successfully"
                )
            }
    }

    // ------------------------------------------------
    // GAME FUNCTIONS
    // ------------------------------------------------

    private fun setupViewModel() {

        val repository = GameRepository()
        val factory = GameViewModelFactory(repository)

        gameViewModel = ViewModelProvider(
            this,
            factory
        )[GameViewModel::class.java]
    }

    private fun setupRecyclerView() {

        cardAdapter = MemoryCardAdapter { cardId ->
            gameViewModel.onCardClicked(cardId)
        }

        binding.rvMemoryCards.adapter = cardAdapter

        binding.rvMemoryCards.layoutManager =
            GridLayoutManager(this, 3)
    }

    // Load unlocked level separately for each signed-in user.
    private fun loadUnlockedLevel() {

        val userId = firebaseAuth.currentUser?.uid ?: "guest"

        unlockedLevel = preferences.getInt(
            "unlocked_level_$userId",
            1
        ).coerceIn(1, 3)
    }

    private fun saveUnlockedLevel() {

        val userId = firebaseAuth.currentUser?.uid ?: "guest"

        preferences.edit()
            .putInt("unlocked_level_$userId", unlockedLevel)
            .apply()
    }

    private fun setupLevelButtons() {
        updateLevelButtons()
    }

    // Show ONLY the level that is being played right now.
    private fun updateLevelButtons() {

        val levelButtons = listOf(
            binding.btnEasy,
            binding.btnMedium,
            binding.btnHard
        )

        levelButtons.forEachIndexed { index, button ->
            button.text = "Level ${index + 1}"
            button.isEnabled = true
            button.alpha = 1f
            button.visibility =
                if (index + 1 == currentLevel) View.VISIBLE else View.GONE
        }
    }

    private fun setupListeners() {

        binding.btnEasy.setOnClickListener {
            startLevel(1)
        }

        binding.btnMedium.setOnClickListener {
            if (unlockedLevel >= 2) {
                startLevel(2)
            } else {
                Toast.makeText(
                    this,
                    "Complete Level 1 first!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.btnHard.setOnClickListener {
            if (unlockedLevel >= 3) {
                startLevel(3)
            } else {
                Toast.makeText(
                    this,
                    "Complete Level 2 first!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.btnRestart.setOnClickListener {
            showMenu(false)
            startLevel(currentLevel)
        }

        binding.btnHint.setOnClickListener {
            gameViewModel.showHint()
        }

        setupMenu()
    }

    // ------------------------------------------------
    // HAMBURGER MENU
    // ------------------------------------------------

    private fun showMenu(show: Boolean) {
        val v = if (show) View.VISIBLE else View.GONE
        binding.menuPanel.visibility = v
        binding.menuScrim.visibility = v
    }

    private fun setupMenu() {

        binding.btnMenu.setOnClickListener {
            showMenu(binding.menuPanel.visibility != View.VISIBLE)
        }

        // Tap outside the panel to close it.
        binding.menuScrim.setOnClickListener { showMenu(false) }

        binding.btnMenuLeaderboard.setOnClickListener {
            showMenu(false)
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        binding.btnMenuLogout.setOnClickListener {
            showMenu(false)
            firebaseAuth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // Back button closes the menu first.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (binding.menuPanel.visibility == View.VISIBLE) {
                        showMenu(false)
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    // Start a particular level.
    private fun startLevel(level: Int) {

        if (level > unlockedLevel) return

        currentLevel = level
        scoreSaveStarted = false
        failedScreenShown = false

        updateLevelButtons()

        val difficulty = when (level) {
            1 -> "Easy"
            2 -> "Medium"
            3 -> "Hard"
            else -> "Easy"
        }

        val columns = if (level == 1) 3 else 4

        binding.rvMemoryCards.layoutManager =
            GridLayoutManager(this, columns)

        binding.tvStatus.text = "Playing Level $level"

        binding.tvStatus.setTextColor(
            android.graphics.Color.rgb(91, 33, 182)
        )

        gameViewModel.startGame(difficulty)
    }

    private fun observeGame() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                // Observe game state.
                launch {

                    gameViewModel.uiState.collect { state ->

                        cardAdapter.submitCards(state.cards)

                        binding.tvMoves.text =
                            "Moves: ${state.moves}/${state.moveLimit}"

                        binding.tvMatchedPairs.text =
                            "Matches: ${state.matchedPairs}"

                        binding.tvTimer.text =
                            "Time: ${state.remainingSeconds}s"

                        binding.btnHint.text =
                            "💡 Hint (${state.hintsRemaining})"

                        binding.btnHint.isEnabled =
                            state.hintsRemaining > 0 &&
                                    !state.isGameComplete &&
                                    !state.isTimeUp &&
                                    !state.isOutOfMoves

                        when {

                            state.isTimeUp -> {

                                binding.tvStatus.text = "⏰ TIME'S UP!"

                                binding.tvStatus.setTextColor(
                                    android.graphics.Color.RED
                                )

                                // Show the "Time's Up" screen once.
                                if (!failedScreenShown) {
                                    failedScreenShown = true
                                    val failedLevel = currentLevel
                                    binding.root.postDelayed({
                                        if (!isFinishing) {
                                            startActivity(
                                                Intent(
                                                    this@MainActivity,
                                                    com.example.memorymatch.activities.FailedActivity::class.java
                                                ).putExtra("failed_level", failedLevel)
                                                    .putExtra("fail_reason", "time")
                                            )
                                            finish()
                                        }
                                    }, 900)
                                }
                            }

                            state.isOutOfMoves -> {

                                binding.tvStatus.text = "😢 OUT OF MOVES!"

                                binding.tvStatus.setTextColor(
                                    android.graphics.Color.RED
                                )

                                if (!failedScreenShown) {
                                    failedScreenShown = true
                                    val failedLevel = currentLevel
                                    binding.root.postDelayed({
                                        if (!isFinishing) {
                                            startActivity(
                                                Intent(
                                                    this@MainActivity,
                                                    com.example.memorymatch.activities.FailedActivity::class.java
                                                ).putExtra("failed_level", failedLevel)
                                                    .putExtra("fail_reason", "moves")
                                            )
                                            finish()
                                        }
                                    }, 1200)
                                }
                            }

                            state.isGameComplete -> {

                                binding.tvStatus.text =
                                    "🎉 Congratulations! You Won!"

                                binding.tvStatus.setTextColor(
                                    android.graphics.Color.rgb(0, 150, 70)
                                )

                                if (!scoreSaveStarted) {
                                    scoreSaveStarted = true
                                    handleLevelCompletion(state)
                                }
                            }

                            else -> {

                                binding.tvStatus.text =
                                    "Find the matching pairs!"

                                binding.tvStatus.setTextColor(
                                    android.graphics.Color.rgb(91, 33, 182)
                                )
                            }
                        }
                    }
                }

                // Observe sound events.
                launch {

                    gameViewModel.soundEvents.collect { sound ->
                        playSound(sound)
                    }
                }
            }
        }
    }

    // Save score and open celebration screen.
    private fun handleLevelCompletion(state: GameUiState) {

        lifecycleScope.launch {

            val user = firebaseAuth.currentUser

            if (user == null) {

                Toast.makeText(
                    this@MainActivity,
                    "Please log in to save your score.",
                    Toast.LENGTH_LONG
                ).show()

                return@launch
            }

            val totalTime = when (currentLevel) {
                1 -> 60
                2 -> 90
                3 -> 120
                else -> 60
            }

            val completionTime =
                (totalTime - state.remainingSeconds).toLong()

            val calculatedScore = (
                    state.matchedPairs * 100 +
                            state.remainingSeconds * 10 -
                            state.moves * 5
                    ).coerceAtLeast(0)

            val gameScore = GameScore(
                userId = user.uid,
                playerName = user.displayName
                    ?: user.email?.substringBefore("@")
                    ?: "Player",
                score = calculatedScore,
                difficulty = "Level $currentLevel",
                stars = state.stars,
                moves = state.moves,
                completionTimeSeconds = completionTime
            )

            try {

                // Save the completed game to Firestore.
                scoreRepository.saveScore(gameScore)

            } catch (e: Exception) {

                Log.e(
                    "MemoryMatch",
                    "Score saving failed",
                    e
                )

                Toast.makeText(
                    this@MainActivity,
                    "Score could not be saved. Check your internet connection.",
                    Toast.LENGTH_LONG
                ).show()
            }

            // Unlock the next level.
            if (currentLevel < 3 && unlockedLevel <= currentLevel) {

                unlockedLevel = currentLevel + 1

                saveUnlockedLevel()
                updateLevelButtons()
            }

            // Open celebration screen.
            val celebrationIntent = Intent(
                this@MainActivity,
                com.example.memorymatch.activities.CelebrationActivity::class.java
            )

            celebrationIntent.putExtra(
                "completed_level",
                currentLevel
            )

            celebrationIntent.putExtra("stars", state.stars)
            celebrationIntent.putExtra("moves", state.moves)
            celebrationIntent.putExtra("move_limit", state.moveLimit)

            startActivity(celebrationIntent)
            finish()
        }
    }

    private fun playSound(sound: GameSound) {

        when (sound) {

            GameSound.CLICK -> {
                toneGenerator?.startTone(
                    ToneGenerator.TONE_PROP_BEEP,
                    100
                )
            }

            GameSound.SUCCESS -> {
                toneGenerator?.startTone(
                    ToneGenerator.TONE_PROP_ACK,
                    250
                )
            }

            GameSound.WRONG -> {
                toneGenerator?.startTone(
                    ToneGenerator.TONE_PROP_NACK,
                    250
                )
            }
        }
    }

    override fun onDestroy() {

        toneGenerator?.release()
        toneGenerator = null

        super.onDestroy()
    }
}