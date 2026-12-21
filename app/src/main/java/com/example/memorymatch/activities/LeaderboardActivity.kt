package com.example.memorymatch.activities

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.memorymatch.adapter.LeaderboardAdapter
import com.example.memorymatch.databinding.ActivityLeaderboardBinding
import com.example.memorymatch.factory.LeaderboardViewModelFactory
import com.example.memorymatch.repository.ScoreRepository
import com.example.memorymatch.viewmodel.LeaderboardViewModel
import kotlinx.coroutines.launch

class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding
    private lateinit var viewModel: LeaderboardViewModel
    private lateinit var leaderboardAdapter: LeaderboardAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupRecyclerView()
        setupClickListeners()
        observeLeaderboard()

        viewModel.loadLeaderboard()
    }

    private fun setupViewModel() {
        val repository = ScoreRepository()

        val factory = LeaderboardViewModelFactory(repository)

        viewModel = ViewModelProvider(
            this,
            factory
        )[LeaderboardViewModel::class.java]
    }

    private fun setupRecyclerView() {
        leaderboardAdapter = LeaderboardAdapter()

        binding.rvLeaderboard.apply {
            layoutManager = LinearLayoutManager(this@LeaderboardActivity)
            adapter = leaderboardAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun observeLeaderboard() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    binding.progressBar.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    binding.tvError.visibility =
                        if (state.errorMessage != null) View.VISIBLE else View.GONE

                    binding.tvError.text = state.errorMessage.orEmpty()

                    binding.tvEmpty.visibility =
                        if (!state.isLoading &&
                            state.errorMessage == null &&
                            state.scores.isEmpty()
                        ) View.VISIBLE else View.GONE

                    binding.rvLeaderboard.visibility =
                        if (state.scores.isNotEmpty()) View.VISIBLE else View.GONE

                    leaderboardAdapter.submitList(state.scores)
                }
            }
        }
    }
}
