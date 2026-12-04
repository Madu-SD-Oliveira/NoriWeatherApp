package com.thebugbusters.noriweatherapp.auth

/** Dono dos dados no modo convidado. Ao criar conta, os registros `local` são reatribuídos. */
const val LOCAL_OWNER_ID = "local"

data class User(
    val id: String,
    val displayName: String?,
    val email: String?,
)

sealed interface Session {
    val ownerId: String

    data object Guest : Session {
        override val ownerId: String = LOCAL_OWNER_ID
    }

    data class SignedIn(val user: User) : Session {
        override val ownerId: String get() = user.id
    }
}

/** Credencial de login. Futuro: Google via Credential Manager. */
sealed interface AuthCredential {
    data class GoogleIdToken(val idToken: String) : AuthCredential
}
