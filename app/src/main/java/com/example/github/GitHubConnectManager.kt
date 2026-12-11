package com.example.github

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GitHubConnectState(
    val isConnected: Boolean = false,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val htmlUrl: String = "",
    val publicRepos: Int = 0,
    val repos: List<GitHubRepo> = emptyList(),
    val isLoading: Boolean = false,
    val lastSyncMessage: String = "",
    val error: String? = null
)

class GitHubConnectManager(
    private val context: Context,
    private val apiService: GitHubApiService = GitHubApiService.create()
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("aiforge_github_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<GitHubConnectState> = _state.asStateFlow()

    init {
        if (_state.value.isConnected) {
            refreshRepositories()
        }
    }

    private fun loadInitialState(): GitHubConnectState {
        val isConnected = prefs.getBoolean("is_connected", false)
        val username = prefs.getString("username", "") ?: ""
        val displayName = prefs.getString("display_name", "") ?: ""
        val avatarUrl = prefs.getString("avatar_url", "") ?: ""
        val htmlUrl = prefs.getString("html_url", "") ?: ""
        val publicRepos = prefs.getInt("public_repos", 0)

        return GitHubConnectState(
            isConnected = isConnected,
            username = username,
            displayName = displayName,
            avatarUrl = avatarUrl,
            htmlUrl = htmlUrl,
            publicRepos = publicRepos
        )
    }

    fun getStoredToken(): String? {
        return prefs.getString("access_token", null)
    }

    /**
     * Connects to GitHub using a Personal Access Token (or OAuth token).
     */
    fun connectWithToken(token: String, onResult: (Boolean, String) -> Unit) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            onResult(false, "Token cannot be empty")
            return
        }

        _state.value = _state.value.copy(isLoading = true, error = null)

        scope.launch {
            try {
                val authHeader = if (cleanToken.startsWith("Bearer ") || cleanToken.startsWith("token ")) {
                    cleanToken
                } else {
                    "token $cleanToken"
                }

                val user = apiService.getAuthenticatedUser(authHeader)
                val repos = try {
                    apiService.getMyRepos(authHeader)
                } catch (e: Exception) {
                    apiService.getUserRepos(user.login)
                }

                prefs.edit()
                    .putBoolean("is_connected", true)
                    .putString("access_token", cleanToken)
                    .putString("username", user.login)
                    .putString("display_name", user.name ?: user.login)
                    .putString("avatar_url", user.avatarUrl)
                    .putString("html_url", user.htmlUrl)
                    .putInt("public_repos", user.publicRepos)
                    .apply()

                withContext(Dispatchers.Main) {
                    _state.value = GitHubConnectState(
                        isConnected = true,
                        username = user.login,
                        displayName = user.name ?: user.login,
                        avatarUrl = user.avatarUrl,
                        htmlUrl = user.htmlUrl,
                        publicRepos = user.publicRepos,
                        repos = repos,
                        isLoading = false,
                        lastSyncMessage = "Connected as @${user.login} (${repos.size} repos loaded)"
                    )
                    onResult(true, "Successfully connected to GitHub as @${user.login}!")
                }
            } catch (e: Exception) {
                Log.e("GitHubConnect", "Connection error", e)
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = e.localizedMessage ?: "Failed to verify GitHub token"
                    )
                    onResult(false, e.localizedMessage ?: "GitHub authentication failed")
                }
            }
        }
    }

    /**
     * Connects via public GitHub username (read-only mode without token).
     */
    fun connectWithUsername(username: String, onResult: (Boolean, String) -> Unit) {
        val cleanUsername = username.trim().removePrefix("@")
        if (cleanUsername.isBlank()) {
            onResult(false, "Username cannot be empty")
            return
        }

        _state.value = _state.value.copy(isLoading = true, error = null)

        scope.launch {
            try {
                val repos = apiService.getUserRepos(cleanUsername)
                val avatar = "https://github.com/$cleanUsername.png"
                val profileUrl = "https://github.com/$cleanUsername"

                prefs.edit()
                    .putBoolean("is_connected", true)
                    .remove("access_token")
                    .putString("username", cleanUsername)
                    .putString("display_name", cleanUsername)
                    .putString("avatar_url", avatar)
                    .putString("html_url", profileUrl)
                    .putInt("public_repos", repos.size)
                    .apply()

                withContext(Dispatchers.Main) {
                    _state.value = GitHubConnectState(
                        isConnected = true,
                        username = cleanUsername,
                        displayName = cleanUsername,
                        avatarUrl = avatar,
                        htmlUrl = profileUrl,
                        publicRepos = repos.size,
                        repos = repos,
                        isLoading = false,
                        lastSyncMessage = "Connected in public explorer mode for @$cleanUsername"
                    )
                    onResult(true, "Connected to public profile @$cleanUsername!")
                }
            } catch (e: Exception) {
                Log.e("GitHubConnect", "User lookup error", e)
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = e.localizedMessage ?: "User not found on GitHub"
                    )
                    onResult(false, "Could not load GitHub user @$cleanUsername")
                }
            }
        }
    }

    /**
     * Refreshes the repository list for the connected user.
     */
    fun refreshRepositories() {
        val username = _state.value.username
        if (username.isBlank()) return

        scope.launch {
            try {
                val token = getStoredToken()
                val repos = if (!token.isNullOrBlank()) {
                    apiService.getMyRepos("token $token")
                } else {
                    apiService.getUserRepos(username)
                }

                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(
                        repos = repos,
                        publicRepos = repos.size,
                        lastSyncMessage = "Refreshed ${repos.size} repositories"
                    )
                }
            } catch (e: Exception) {
                Log.w("GitHubConnect", "Failed to refresh repositories", e)
            }
        }
    }

    /**
     * Exports a creation's metadata or code to GitHub Gists.
     */
    fun exportToGist(
        fileName: String,
        content: String,
        description: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val token = getStoredToken()
        if (token.isNullOrBlank()) {
            onResult(false, "Personal Access Token required to publish Gists. Please connect with a token.")
            return
        }

        scope.launch {
            try {
                val request = CreateGistRequest(
                    description = description,
                    public = true,
                    files = mapOf(fileName to GistFileContent(content))
                )
                val response = apiService.createGist("token $token", request)
                withContext(Dispatchers.Main) {
                    onResult(true, response.htmlUrl)
                }
            } catch (e: Exception) {
                Log.e("GitHubConnect", "Gist export failed", e)
                withContext(Dispatchers.Main) {
                    onResult(false, e.localizedMessage ?: "Failed to export Gist to GitHub")
                }
            }
        }
    }

    /**
     * Disconnects the GitHub account.
     */
    fun disconnect() {
        prefs.edit().clear().apply()
        _state.value = GitHubConnectState()
    }
}
