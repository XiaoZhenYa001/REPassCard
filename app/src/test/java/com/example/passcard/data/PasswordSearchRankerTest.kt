package com.example.passcard.data

import com.example.passcard.ui.screens.PasswordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordSearchRankerTest {
    private val fakePinyin = PinyinConverter { text ->
        when (text.trim()) {
            "微信" -> listOfNotNull(buildPinyinReadingFromLatin("wei xin"))
            "微信支付" -> listOfNotNull(buildPinyinReadingFromLatin("wei xin zhi fu"))
            "企业微信" -> listOfNotNull(buildPinyinReadingFromLatin("qi ye wei xin"))
            "招商银行" -> listOfNotNull(buildPinyinReadingFromLatin("zhao shang yin hang"))
            "网易云音乐" -> listOfNotNull(buildPinyinReadingFromLatin("wang yi yun yin yue"))
            "工作" -> listOfNotNull(buildPinyinReadingFromLatin("gong zuo"))
            else -> emptyList()
        }
    }

    private val ranker = PasswordSearchRanker(pinyinConverter = fakePinyin)

    private fun item(
        id: String,
        name: String = "",
        username: String = "",
        phone: String = "",
        email: String = "",
        password: String = "P@ssw0rd!",
        category: String = "",
        note: String = "",
        website: String = "",
        customFields: List<CustomField> = emptyList(),
        isPinned: Boolean = false,
        updatedAt: Long = 100L
    ) = PasswordItem(
        id = id,
        name = name,
        username = username,
        phone = phone,
        email = email,
        password = password,
        category = category,
        note = note,
        website = website,
        customFields = customFields,
        isPinned = isPinned,
        updatedAt = updatedAt
    )

    @Test
    fun `ranks fields by relevance with website outranking note and category`() {
        val items = listOf(
            item(id = "note", name = "Notes", note = "github login backup"),
            item(id = "custom", name = "Portal", customFields = listOf(CustomField("Site", "github"))),
            item(id = "name-mid", name = "bigithubx"),
            item(id = "user", name = "Dev Account", username = "github_bot"),
            item(id = "name-camel", name = "MyGitHubBackup"),
            item(id = "website", name = "代码托管", website = "https://www.github.com/login"),
            item(id = "name-prefix", name = "GitHub Enterprise"),
            item(id = "name-exact", name = "GitHub")
        )

        val ranked = ranker.search(items, PasswordSearch("github"))
        assertEquals(
            listOf("name-exact", "name-prefix", "website", "name-camel", "user", "name-mid", "custom", "note"),
            ranked.map { it.item.id }
        )
    }

    @Test
    fun `website host match beats note exact match`() {
        val items = listOf(
            item(id = "note", name = "Example personal", note = "example.test", updatedAt = 500L),
            item(id = "site", name = "Example account", website = "https://www.Example.test/login", updatedAt = 100L)
        )

        val ranked = ranker.search(items, PasswordSearch("example.test"))
        assertEquals(listOf("site", "note"), ranked.map { it.item.id })
        assertEquals(PasswordSearchField.WEBSITE, ranked.first().match?.field)
        assertEquals("example.test", ranked.first().match?.displayValue)
    }

    @Test
    fun `word boundary prefix outranks mid-word substring`() {
        val items = listOf(
            item(id = "mid", name = "Amusement Park", updatedAt = 500L),
            item(id = "word", name = "Apple Music", updatedAt = 100L)
        )

        val ranked = ranker.search(items, PasswordSearch("mus"))
        assertEquals(listOf("word", "mid"), ranked.map { it.item.id })
    }

    @Test
    fun `multi-word query matches across fields and rewards contiguous phrase`() {
        val items = listOf(
            item(id = "split", name = "Apple", note = "music subscription"),
            item(id = "phrase", name = "Apple Music"),
            item(id = "cross-field", name = "企业邮箱", category = "Work", note = "公司内部")
        )

        val appleMusic = ranker.search(items, PasswordSearch("apple music"))
        assertEquals(listOf("phrase", "split"), appleMusic.map { it.item.id })
        assertNull(appleMusic[0].match)
        assertEquals(PasswordSearchField.NOTE, appleMusic[1].match?.field)

        val crossField = ranker.search(items, PasswordSearch("公司 邮箱"))
        assertEquals(listOf("cross-field"), crossField.map { it.item.id })
        assertEquals(PasswordSearchField.NOTE, crossField.first().match?.field)
    }

    @Test
    fun `global search excludes plaintext password while scoped password search matches without leaking text`() {
        val items = listOf(
            item(id = "secret", name = "Bank", password = "MySecretPassword99")
        )

        val global = ranker.search(items, PasswordSearch("MySecretPassword99"))
        assertTrue(global.isEmpty())

        val scoped = ranker.search(items, PasswordSearch("MySecret", PasswordSearchField.PASSWORD))
        assertEquals(listOf("secret"), scoped.map { it.item.id })
        val match = scoped.first().match
        assertNotNull(match)
        assertEquals(PasswordSearchField.PASSWORD, match!!.field)
        assertEquals("", match.displayValue)
        assertEquals("匹配密码", formatSearchMatchHint(match, isChinese = true))
        assertEquals("Matched password", formatSearchMatchHint(match, isChinese = false))
    }

    @Test
    fun `pinned item breaks same-tier ties without overtaking exact match`() {
        val items = listOf(
            item(id = "pinned-note", name = "Misc", note = "github", isPinned = true, updatedAt = 900L),
            item(id = "unpinned-exact", name = "GitHub", isPinned = false, updatedAt = 500L),
            item(id = "pinned-exact", name = "GitHub", isPinned = true, updatedAt = 100L)
        )

        val ranked = ranker.search(items, PasswordSearch("github"))
        assertEquals(listOf("pinned-exact", "unpinned-exact", "pinned-note"), ranked.map { it.item.id })
    }

    @Test
    fun `acronym and typo tolerance find intended records without polluting short queries`() {
        val items = listOf(
            item(id = "gh", name = "GitHub"),
            item(id = "gl", name = "GitLab"),
            item(id = "vsc", name = "Visual Studio Code")
        )

        val acronym = ranker.search(items, PasswordSearch("gh"))
        assertEquals(listOf("gh"), acronym.map { it.item.id })

        val vsc = ranker.search(items, PasswordSearch("vsc"))
        assertEquals(listOf("vsc"), vsc.map { it.item.id })

        val transposition = ranker.search(items, PasswordSearch("githbu"))
        assertEquals(listOf("gh"), transposition.map { it.item.id })

        val deletion = ranker.search(items, PasswordSearch("githb"))
        assertEquals(listOf("gh"), deletion.map { it.item.id })

        val insertion = ranker.search(items, PasswordSearch("gitthub"))
        assertEquals(listOf("gh"), insertion.map { it.item.id })

        val shortNoFuzzy = ranker.search(items, PasswordSearch("gix"))
        assertTrue(shortNoFuzzy.isEmpty())
    }

    @Test
    fun `pinyin full, initials, and syllable boundaries rank intuitively`() {
        val items = listOf(
            item(id = "note-wx", name = "其他", note = "wx123"),
            item(id = "qywx", name = "企业微信"),
            item(id = "wxzf", name = "微信支付"),
            item(id = "wx", name = "微信"),
            item(id = "cmb", name = "招商银行"),
            item(id = "netease", name = "网易云音乐")
        )

        val wxResults = ranker.search(items, PasswordSearch("wx"))
        assertEquals(listOf("wx", "wxzf", "qywx", "note-wx"), wxResults.map { it.item.id })

        val bankInitials = ranker.search(items, PasswordSearch("zsyh"))
        assertEquals(listOf("cmb"), bankInitials.map { it.item.id })

        val bankSyllable = ranker.search(items, PasswordSearch("yinhang"))
        assertEquals(listOf("cmb"), bankSyllable.map { it.item.id })

        val musicInitials = ranker.search(items, PasswordSearch("wyyyy"))
        assertEquals(listOf("netease"), musicInitials.map { it.item.id })
    }

    @Test
    fun `polyphone override helper rewrites common banking and music words`() {
        val bank = AndroidIcuPinyinConverter.applyCommonPolyphoneOverrides("招商银行")
        assertTrue(bank.contains("yin hang"))

        val music = AndroidIcuPinyinConverter.applyCommonPolyphoneOverrides("网易云音乐")
        assertTrue(music.contains("yin yue"))
    }

    @Test
    fun `match hints hide visible fields and protect custom field values`() {
        val items = listOf(
            item(
                id = "card",
                name = "Work VPN",
                email = "alice@work.com",
                username = "alice_vpn",
                website = "https://vpn.work.example/auth",
                customFields = listOf(CustomField("PIN码", "884899"))
            )
        )

        // Matching visible name or primary account (email) produces no redundant hint.
        assertNull(ranker.search(items, PasswordSearch("Work VPN")).first().match)
        assertNull(ranker.search(items, PasswordSearch("alice@work.com")).first().match)

        // Matching hidden secondary username displays username hint.
        val userMatch = ranker.search(items, PasswordSearch("alice_vpn")).first().match
        assertNotNull(userMatch)
        assertEquals(PasswordSearchField.USERNAME, userMatch!!.field)
        assertEquals("账号 · alice_vpn", formatSearchMatchHint(userMatch, isChinese = true))

        // Matching custom field value shows ONLY label, never the value itself.
        val customMatch = ranker.search(items, PasswordSearch("884899")).first().match
        assertNotNull(customMatch)
        assertEquals(PasswordSearchField.CUSTOM, customMatch!!.field)
        val formatted = formatSearchMatchHint(customMatch, isChinese = true)
        assertEquals("自定义 · PIN码", formatted)
        assertFalse(formatted.contains("884899"))
    }

    @Test
    fun `edit distance one verifier handles all four operations accurately`() {
        assertTrue(PasswordSearchRanker.isWithinEditDistanceOne("github", "githbu"))
        assertTrue(PasswordSearchRanker.isWithinEditDistanceOne("github", "githb"))
        assertTrue(PasswordSearchRanker.isWithinEditDistanceOne("github", "gitthub"))
        assertTrue(PasswordSearchRanker.isWithinEditDistanceOne("github", "gothub"))
        assertFalse(PasswordSearchRanker.isWithinEditDistanceOne("github", "gitlab"))
        assertFalse(PasswordSearchRanker.isWithinEditDistanceOne("github", "git"))
    }
}
