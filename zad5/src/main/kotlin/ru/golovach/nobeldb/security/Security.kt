package ru.golovach.nobeldb.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Date
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class JwtService(
    secret: String = System.getenv("JWT_SECRET") ?: "golovach-ikbo-63-23-nobel-prize-api-secret-key-2026",
    val issuer: String = "nobel-api",
    val audience: String = "nobel-clients",
    val ttlMs: Long = 30 * 60 * 1000
) {
    init { require(secret.length >= 32) }
    private val algorithm = Algorithm.HMAC256(secret)
    val verifier: JWTVerifier = JWT.require(algorithm).withIssuer(issuer).withAudience(audience).build()

    fun createToken(userId: Int, username: String, role: String): String = JWT.create()
        .withIssuer(issuer).withAudience(audience)
        .withClaim("userId", userId).withClaim("username", username).withClaim("role", role)
        .withExpiresAt(Date(System.currentTimeMillis() + ttlMs))
        .sign(algorithm)
}

object Passwords {
    private const val ITER = 65_536
    fun hash(password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return enc(salt) + ":" + enc(derive(password, salt))
    }
    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":"); if (parts.size != 2) return false
        return MessageDigest.isEqual(derive(password, dec(parts[0])), dec(parts[1]))
    }
    private fun derive(p: String, salt: ByteArray) =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(p.toCharArray(), salt, ITER, 256)).encoded
    private fun enc(b: ByteArray) = Base64.getEncoder().encodeToString(b)
    private fun dec(s: String) = Base64.getDecoder().decode(s)
}
