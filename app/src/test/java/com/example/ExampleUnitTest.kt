package com.example

import com.example.data.BenchmarkRecordEntity
import com.example.data.HealthCheckRecordEntity
import com.example.data.HealthStatus
import com.example.data.LeaderboardSort
import com.example.data.MagpieModelItem
import com.example.data.ModelPreferenceEntity
import com.example.data.QuotaWindowItem
import com.example.data.RoutingGroupEntity
import com.example.data.ServerProfileEntity
import com.example.domain.ScoreboardCalculator
import com.example.security.InMemorySecretVault
import com.example.security.NetworkSecurityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fast JVM unit tests for Magpie Pulse security, URL/QR parsing, vault isolation,
 * CLI command generation, and scoreboard/pooling domain logic.
 */
class ExampleUnitTest {

    @Test
    fun networkSecurityValidator_classifiesPrivateAndPublicHostsAccurately() {
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("127.0.0.1"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("localhost"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("192.168.1.42"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("10.0.0.5"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("172.20.1.9"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("100.84.12.5")) // Tailscale CGNAT
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("macbook.local"))
        assertTrue(NetworkSecurityValidator.isPrivateOrLocalHost("gateway.tail123.ts.net"))

        assertFalse(NetworkSecurityValidator.isPrivateOrLocalHost("magpie.example.com"))
        assertFalse(NetworkSecurityValidator.isPrivateOrLocalHost("8.8.8.8"))

        // Public host with HTTP is insecure; HTTPS is safe; LAN with HTTP is allowed
        assertTrue(NetworkSecurityValidator.isInsecurePublicCleartext("magpie.example.com", useHttps = false))
        assertFalse(NetworkSecurityValidator.isInsecurePublicCleartext("magpie.example.com", useHttps = true))
        assertFalse(NetworkSecurityValidator.isInsecurePublicCleartext("192.168.1.42", useHttps = false))
        assertFalse(NetworkSecurityValidator.isInsecurePublicCleartext("100.84.12.5", useHttps = false))
    }

    @Test
    fun qrPairingParser_parsesMagpieAndHttpsPayloads() {
        val lanQr = NetworkSecurityValidator.parsePairingPayload(
            "magpie://192.168.1.50:3425?webUiPort=3430&name=Office%20Node&key=sk-magpie-123&token=ui-456"
        )
        assertNotNull(lanQr)
        assertEquals("Office Node", lanQr!!.name)
        assertEquals("192.168.1.50", lanQr.host)
        assertEquals(3425, lanQr.gatewayPort)
        assertEquals(3430, lanQr.webUiPort)
        assertFalse(lanQr.useHttps)
        assertEquals("sk-magpie-123", lanQr.gatewayBearerKey)
        assertEquals("ui-456", lanQr.webUiToken)

        val publicHttps = NetworkSecurityValidator.parsePairingPayload(
            "https://magpie.example.com?name=Prod&key=secret-key"
        )
        assertNotNull(publicHttps)
        assertTrue(publicHttps!!.useHttps)
        assertEquals(443, publicHttps.gatewayPort)
        assertEquals("magpie.example.com", publicHttps.host)
        assertEquals("secret-key", publicHttps.gatewayBearerKey)

        assertNull(NetworkSecurityValidator.parsePairingPayload("   "))
    }

    @Test
    fun serverProfile_formatsHttpAndHttpsBaseUrlsCleanly() {
        val local = ServerProfileEntity(
            name = "Local",
            host = "127.0.0.1",
            gatewayPort = 3425,
            webUiPort = 3430,
            useHttps = false
        )
        assertEquals("http://127.0.0.1:3425", local.gatewayBaseUrl)
        assertEquals("http://127.0.0.1:3430", local.webUiBaseUrl)

        val tlsProxy = ServerProfileEntity(
            name = "Cloud",
            host = "magpie.example.com",
            gatewayPort = 443,
            webUiPort = 443,
            useHttps = true
        )
        assertEquals("https://magpie.example.com", tlsProxy.gatewayBaseUrl)
        assertEquals("https://magpie.example.com", tlsProxy.webUiBaseUrl)
    }

    @Test
    fun secretVault_storesAndDeletesSecretsByRefWithoutLeaking() {
        val vault = InMemorySecretVault()
        val ref = NetworkSecurityValidator.generateSecretRef()
        assertFalse(vault.hasAnySecrets(ref))

        vault.saveProfileSecrets(ref, "gw-secret-token", "webui-admin-token")
        assertTrue(vault.hasAnySecrets(ref))
        assertEquals("gw-secret-token", vault.getGatewayBearerKey(ref))
        assertEquals("webui-admin-token", vault.getWebUiToken(ref))

        vault.deleteProfileSecrets(ref)
        assertFalse(vault.hasAnySecrets(ref))
        assertEquals("", vault.getGatewayBearerKey(ref))
    }

    @Test
    fun routingGroup_generatesValidMagpieCliCommand() {
        val group = RoutingGroupEntity(
            groupId = "group/coding-fast",
            mode = "smart",
            membersCsv = "anthropic/claude-sonnet-4, openai/gpt-4.1"
        )
        assertEquals(
            "magpie group add coding-fast --mode smart anthropic/claude-sonnet-4 openai/gpt-4.1",
            group.toMagpieCliCommand()
        )
    }

    @Test
    fun scoreboardCalculator_ranksModelsAndExcludesRemovedPreferences() {
        val now = 1_750_000_000_000L
        val benchmarks = listOf(
            BenchmarkRecordEntity(
                modelId = "openai/gpt-4o-mini",
                provider = "openai",
                presetName = "Speed Test",
                promptText = "Hi",
                ttftMs = 130L,
                tps = 82.0,
                totalTimeMs = 1200L,
                tokenCount = 90,
                reasoningText = "",
                outputText = "OK",
                success = true,
                timestamp = now
            ),
            BenchmarkRecordEntity(
                modelId = "anthropic/claude-opus",
                provider = "anthropic",
                presetName = "Speed Test",
                promptText = "Hi",
                ttftMs = 480L,
                tps = 28.0,
                totalTimeMs = 3100L,
                tokenCount = 85,
                reasoningText = "",
                outputText = "OK",
                success = true,
                timestamp = now
            ),
            BenchmarkRecordEntity(
                modelId = "removed/legacy",
                provider = "removed",
                presetName = "Speed Test",
                promptText = "Hi",
                ttftMs = 90L,
                tps = 120.0,
                totalTimeMs = 500L,
                tokenCount = 60,
                reasoningText = "",
                outputText = "OK",
                success = true,
                timestamp = now
            )
        )
        val health = listOf(
            HealthCheckRecordEntity(
                modelId = "openai/gpt-4o-mini",
                provider = "openai",
                status = HealthStatus.HEALTHY.name,
                httpCode = 200,
                latencyMs = 120L,
                timestamp = now
            )
        )
        val prefs = listOf(
            ModelPreferenceEntity(modelId = "removed/legacy", disabled = true, removed = true)
        )

        val ranked = ScoreboardCalculator.computeScoreboardEntries(
            benchmarks = benchmarks,
            healthChecks = health,
            sortMode = LeaderboardSort.COMPOSITE,
            prefs = prefs
        )

        assertEquals(2, ranked.size)
        assertEquals("openai/gpt-4o-mini", ranked.first().modelId)
        assertTrue(ranked.first().compositeScore > ranked.last().compositeScore)
    }

    @Test
    fun providerTagGroups_groupsEnabledNonGroupModelsByProvider() {
        val models = listOf(
            MagpieModelItem(id = "anthropic/claude-sonnet-4", provider = "anthropic", isGroup = false),
            MagpieModelItem(id = "anthropic/claude-haiku", provider = "anthropic", isGroup = false),
            MagpieModelItem(id = "openai/gpt-4.1", provider = "openai", isGroup = false),
            MagpieModelItem(id = "group/existing", provider = "group", isGroup = true)
        )
        val existing = listOf(
            RoutingGroupEntity(groupId = "group/openai-pool", mode = "smart", membersCsv = "openai/gpt-4.1")
        )
        val summaries = ScoreboardCalculator.buildProviderTagGroups(models, existing)
        assertEquals(2, summaries.size)
        assertEquals("anthropic", summaries[0].provider)
        assertEquals(2, summaries[0].modelIds.size)
        assertFalse(summaries[0].alreadyExists)
        assertEquals("openai", summaries[1].provider)
        assertTrue(summaries[1].alreadyExists)
    }

    @Test
    fun quotaWindow_formatsCountdownCleanly() {
        val now = 1_750_000_000_000L
        val quota = QuotaWindowItem(
            id = "q1",
            provider = "anthropic",
            label = "Claude 5h Window",
            usedPercent = 40f,
            remainingPercent = 60f,
            resetAtEpochMs = now + 95 * 60_000L
        )
        assertEquals(95L, quota.minutesUntilReset(now))
        assertEquals("Resets in 1h 35m", quota.formattedResetCountdown(now))
    }
}
