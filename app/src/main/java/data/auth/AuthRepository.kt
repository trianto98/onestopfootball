package com.example.onestopfootball.data.auth

import android.util.Patterns
import com.example.onestopfootball.data.local.UserDao
import com.example.onestopfootball.data.local.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

class AuthRepository(
    private val userDao: UserDao
) {

    /** Create a local account and automatically activate its session. */
    suspend fun register(
        usernameInput: String,
        emailInput: String,
        password: String,
        confirmPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        try {
            val username = usernameInput.trim()
            val email = emailInput.trim()

            if (username.isBlank()) {
                return@withContext AuthResult.Failure("Username wajib diisi.")
            }

            if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                return@withContext AuthResult.Failure("Masukkan alamat email yang valid.")
            }

            val passwordError = validatePassword(password)
            if (passwordError != null) {
                return@withContext AuthResult.Failure(passwordError)
            }

            if (password != confirmPassword) {
                return@withContext AuthResult.Failure("Password dan konfirmasi password tidak sama.")
            }

            if (!PasswordHasher.isSupported()) {
                return@withContext AuthResult.Failure(
                    "Autentikasi membutuhkan Android 8.0 atau lebih baru."
                )
            }

            val usernameKey = username.lowercase(Locale.ROOT)
            val emailKey = email.lowercase(Locale.ROOT)

            if (userDao.findByUsername(usernameKey) != null) {
                return@withContext AuthResult.Failure("Username sudah terdaftar.")
            }

            if (userDao.findByEmail(emailKey) != null) {
                return@withContext AuthResult.Failure("Email sudah terdaftar.")
            }

            val hashed = withContext(Dispatchers.Default) {
                PasswordHasher.createHash(password)
            }

            val newUser = UserEntity(
                username = username,
                usernameKey = usernameKey,
                email = email,
                emailKey = emailKey,
                passwordHash = hashed.hash,
                passwordSalt = hashed.salt,
                passwordAlgorithm = hashed.algorithm,
                passwordIterations = hashed.iterations
            )

            val insertedId = userDao.insertUser(newUser)
            if (insertedId == -1L) {
                return@withContext AuthResult.Failure(
                    "Username atau email sudah digunakan."
                )
            }

            val userId = insertedId.toInt()
            userDao.setActiveUser(userId)
            val savedUser = userDao.findById(userId)
                ?: return@withContext AuthResult.Failure(
                    "Akun berhasil dibuat, tetapi data pengguna tidak dapat dibaca."
                )

            if (!savedUser.isActive) {
                return@withContext AuthResult.Failure(
                    "Akun berhasil dibuat, tetapi session tidak dapat diaktifkan. Silakan login."
                )
            }

            AuthResult.Success(savedUser)
        } catch (exception: Exception) {
            AuthResult.Failure(
                exception.localizedMessage ?: "Registrasi gagal. Silakan coba lagi."
            )
        }
    }

    /** Login uses email because the existing LoginScreen asks for an email. */
    suspend fun login(
        emailInput: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        try {
            val email = emailInput.trim()

            if (email.isBlank() || password.isBlank()) {
                return@withContext AuthResult.Failure("Email dan password wajib diisi.")
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                return@withContext AuthResult.Failure("Alamat email tidak valid.")
            }

            if (!PasswordHasher.isSupported()) {
                return@withContext AuthResult.Failure(
                    "Autentikasi membutuhkan Android 8.0 atau lebih baru."
                )
            }

            val emailKey = email.lowercase(Locale.ROOT)
            val user = userDao.findByEmail(emailKey)
                ?: return@withContext AuthResult.Failure(
                    "Email atau password salah."
                )

            val passwordMatches = withContext(Dispatchers.Default) {
                PasswordHasher.verify(
                    password = password,
                    encodedSalt = user.passwordSalt,
                    encodedHash = user.passwordHash,
                    algorithm = user.passwordAlgorithm,
                    iterations = user.passwordIterations
                )
            }

            if (!passwordMatches) {
                return@withContext AuthResult.Failure("Email atau password salah.")
            }

            userDao.setActiveUser(user.id)
            AuthResult.Success(user.copy(isActive = true))
        } catch (exception: Exception) {
            AuthResult.Failure(
                exception.localizedMessage ?: "Login gagal. Silakan coba lagi."
            )
        }
    }

    suspend fun getActiveUser(): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getActiveUser()
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        userDao.clearActiveUsers()
    }

    /** Save favorite club, league, and avatar for the selected local user. */
    suspend fun saveFavoriteSetup(
        userId: Int,
        teamId: Int,
        teamName: String,
        teamLogo: String,
        leagueId: Int,
        leagueName: String,
        avatarId: String
    ): AuthResult = withContext(Dispatchers.IO) {
        try {
            if (teamId <= 0 || leagueId <= 0 || teamName.isBlank() ||
                teamLogo.isBlank() || leagueName.isBlank() || avatarId.isBlank()
            ) {
                return@withContext AuthResult.Failure(
                    "Pilih klub dan avatar terlebih dahulu."
                )
            }

            val currentUser = userDao.findById(userId)
                ?: return@withContext AuthResult.Failure("Data pengguna tidak ditemukan.")

            val updatedRows = userDao.updateFavoriteSetup(
                userId = userId,
                avatarId = avatarId,
                teamId = teamId,
                teamName = teamName,
                teamLogo = teamLogo,
                leagueId = leagueId,
                leagueName = leagueName
            )

            if (updatedRows != 1) {
                return@withContext AuthResult.Failure("Gagal menyimpan personalisasi.")
            }

            AuthResult.Success(
                currentUser.copy(
                    avatarId = avatarId,
                    favoriteTeamId = teamId,
                    favoriteTeamName = teamName,
                    favoriteTeamLogo = teamLogo,
                    favoriteLeagueId = leagueId,
                    favoriteLeagueName = leagueName
                )
            )
        } catch (exception: Exception) {
            AuthResult.Failure(
                exception.localizedMessage ?: "Gagal menyimpan personalisasi."
            )
        }
    }

    private fun validatePassword(password: String): String? {
        if (password.length < 8) {
            return "Password minimal 8 karakter."
        }
        if (password.none { it.isLowerCase() }) {
            return "Password harus memiliki minimal satu huruf kecil."
        }
        if (password.none { it.isUpperCase() }) {
            return "Password harus memiliki minimal satu huruf besar."
        }
        if (password.none { it.isDigit() }) {
            return "Password harus memiliki minimal satu angka."
        }
        if (password.none { !it.isLetterOrDigit() && !it.isWhitespace() }) {
            return "Password harus memiliki minimal satu simbol."
        }
        return null
    }
}