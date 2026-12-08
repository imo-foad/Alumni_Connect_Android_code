import pathlib
M = pathlib.Path("app/src/main/java/com/example/alumni_connect_ai_redesign")
T = pathlib.Path("app/src/test/java/com/example/alumni_connect_ai_redesign")
PKG = "com.example.alumni_connect_ai_redesign"

def sub(p, old, new):
    s = p.read_text(encoding="utf-8")
    if new in s:
        print("already:", p.name); return
    assert old in s, (p.name, old[:60])
    p.write_text(s.replace(old, new, 1), encoding="utf-8"); print("fixed:", p.name)

def create(p, text):
    if p.exists():
        print("already:", p.name); return
    p.write_text(text, encoding="utf-8"); print("created:", p.name)

create(M/"data/repository/DemoAccount.kt", f'''package {PKG}.data.repository

import {PKG}.domain.model.IdentityKind

/**
 * الديمو فقط: آخر بريد اتسجّل بيه الدخول. FakeAuthRepository بتكتبه وFakeIdentityRepository
 * بتقرأه مرة واحدة عشان تختار الهوية الافتراضية. مفيش شاشة بتحدد دور، وفي الباك إند الحقيقي
 * الهوية الافتراضية بتيجي من الحساب نفسه (AccountEntryRepository) ومفيش الكلاس ده.
 *
 * القاعدة (على أجزاء البريد المفصولة بأي حاجة غير الحروف): dr / prof / faculty / doctor ← هيئة تدريس،
 * admin ← أدمن، company / hr ← شركة، student ← طالب، غير كده ← خريج.
 */
class DemoAccount {{
    @Volatile
    private var email: String? = null

    fun signedInWith(email: String) {{
        this.email = email
    }}

    /** بيرجّع الهوية المطلوبة للبريد الأخير ويمسحه؛ null لو مفيش دخول جديد (الهوية الحالية تفضل). */
    fun takePreferredKind(): IdentityKind? {{
        val current = email ?: return null
        email = null
        return kindFor(current)
    }}

    companion object {{
        fun kindFor(email: String): IdentityKind {{
            val tokens = email.lowercase().split(Regex("[^a-z]+")).filter {{ it.isNotEmpty() }}
            fun starts(vararg prefixes: String) = tokens.any {{ t -> prefixes.any {{ t.startsWith(it) }} }}
            fun exact(vararg words: String) = tokens.any {{ it in words }}
            return when {{
                exact("dr", "prof") || starts("faculty", "doctor") -> IdentityKind.FACULTY
                starts("admin") -> IdentityKind.ADMIN
                exact("hr") || starts("company") -> IdentityKind.COMPANY
                starts("student") -> IdentityKind.STUDENT
                else -> IdentityKind.GRADUATE
            }}
        }}
    }}
}}
''')

sub(M/"data/repository/FakeAuthRepository.kt",
    "    private val latencyMillis: Long = 900L\n) : AuthRepository {",
    "    private val latencyMillis: Long = 900L,\n    private val demoAccount: DemoAccount = DemoAccount()\n) : AuthRepository {")
sub(M/"data/repository/FakeAuthRepository.kt",
    "            return AppResult.Failure(AppError.Unauthorized)\n        }\n        return AppResult.Success(\n            AccountTokens(",
    "            return AppResult.Failure(AppError.Unauthorized)\n        }\n        demoAccount.signedInWith(identifier)\n        return AppResult.Success(\n            AccountTokens(")

f = M/"data/repository/FakeIdentityRepository.kt"
sub(f, "    private val entry: AccountEntryScenario = AccountEntryScenario.SINGLE_DEFAULT\n) : IdentityRepository",
    "    private val entry: AccountEntryScenario = AccountEntryScenario.SINGLE_DEFAULT,\n    private val demoAccount: DemoAccount = DemoAccount()\n) : IdentityRepository")
sub(f, "        val visible = when (entry) {",
    "        // الديمو: الهوية الافتراضية بتتبع بريد الدخول (مرة واحدة). بدون دخول جديد الهوية الحالية تفضل.\n"
    "        if (entry == AccountEntryScenario.SINGLE_DEFAULT) {\n"
    "            demoAccount.takePreferredKind()?.let { kind ->\n"
    "                if (identities.any { it.kind == kind }) {\n"
    "                    identities = identities.map { it.copy(isActive = it.kind == kind) }\n"
    "                }\n"
    "            }\n"
    "        }\n"
    "        val visible = when (entry) {")

c = M/"core/di/AppContainer.kt"
sub(c, "import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository\n",
    "import com.example.alumni_connect_ai_redesign.data.repository.DemoAccount\nimport com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository\n")
sub(c, "    override val authRepository: AuthRepository by lazy {\n        FakeAuthRepository(dispatchers = dispatchers)",
    "    /** ديمو: الدخول بيكتب البريد هنا والهويات بتقرأه. نفس الكائن للاتنين. */\n    private val demoAccount = DemoAccount()\n\n    override val authRepository: AuthRepository by lazy {\n        FakeAuthRepository(dispatchers = dispatchers, demoAccount = demoAccount)")
sub(c, "        FakeIdentityRepository(dispatchers = dispatchers)",
    "        FakeIdentityRepository(dispatchers = dispatchers, demoAccount = demoAccount)")

e = T/"viewmodel/EntryViewModelTest.kt"
sub(e, "import com.example.alumni_connect_ai_redesign.data.repository.AccountEntryScenario\n",
    "import com.example.alumni_connect_ai_redesign.data.repository.AccountEntryScenario\nimport com.example.alumni_connect_ai_redesign.data.repository.DemoAccount\n")
s = e.read_text(encoding="utf-8")
if "theEmailTypedAtSignInPicksTheEntryIdentity" not in s:
    add = '''
    private fun vmFor(email: String, entry: AccountEntryScenario = AccountEntryScenario.SINGLE_DEFAULT): EntryViewModel {
        val demo = DemoAccount()
        demo.signedInWith(email)
        return EntryViewModel(FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, entry = entry, demoAccount = demo))
    }

    @Test
    fun theEmailTypedAtSignInPicksTheEntryIdentity() = runTest(dispatcher) {
        listOf(
            "dr.sara@example.com" to IdentityKind.FACULTY,
            "admin@example.com" to IdentityKind.ADMIN,
            "hr@nile.com" to IdentityKind.COMPANY,
            "student1@example.com" to IdentityKind.STUDENT,
            "sara@example.com" to IdentityKind.GRADUATE
        ).forEach { (email, kind) ->
            val vm = vmFor(email)
            advanceUntilIdle()
            val event = vm.events.first() as EntryEvent.Go
            TerminalReport.expectEquals("$feature/$email", EntryDestination.Home(kind), event.destination)
            TerminalReport.step(feature, "$email -> $kind")
        }
    }

    @Test
    fun severalIdentitiesStillOpenThePickerWhateverTheEmail() = runTest(dispatcher) {
        val vm = vmFor("dr.sara@example.com", AccountEntryScenario.MULTIPLE)
        advanceUntilIdle()
        val event = vm.events.first() as EntryEvent.Go
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, event.destination)
        TerminalReport.step(feature, "multiple + email -> identities")
    }
}
'''
    k = s.rstrip().rfind("}")
    e.write_text(s[:k].rstrip("\n") + "\n" + add, encoding="utf-8"); print("fixed:", e.name)
else: print("already:", e.name)

create(T/"repository/DemoAccountTest.kt", f'''package {PKG}.repository

import {PKG}.data.repository.DemoAccount
import {PKG}.data.repository.FakeAuthRepository
import {PKG}.data.repository.FakeIdentityRepository
import {PKG}.domain.model.EntryDestination
import {PKG}.domain.model.EntryRules
import {PKG}.domain.model.IdentityKind
import {PKG}.testkit.TerminalReport
import {PKG}.testkit.TestDispatchers
import {PKG}.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الديمو: بريد الدخول بيحدد الهوية الافتراضية. */
class DemoAccountTest {{
    private val feature = "DemoAccount"

    @Test
    fun theRuleMapsEmailsToIdentities() {{
        val cases = mapOf(
            "dr.ahmed@mans.edu.eg" to IdentityKind.FACULTY,
            "faculty@example.com" to IdentityKind.FACULTY,
            "doctor_sara@example.com" to IdentityKind.FACULTY,
            "admin@example.com" to IdentityKind.ADMIN,
            "company@example.com" to IdentityKind.COMPANY,
            "hr.nile@example.com" to IdentityKind.COMPANY,
            "student42@example.com" to IdentityKind.STUDENT,
            "andrew@example.com" to IdentityKind.GRADUATE,
            "01012345678" to IdentityKind.GRADUATE
        )
        cases.forEach {{ (email, kind) -> TerminalReport.expectEquals("$feature/$email", kind, DemoAccount.kindFor(email)) }}
    }}

    @Test
    fun signingInRemembersTheEmailForTheEntryOnlyOnce() = runBlocking<Unit> {{
        val demo = DemoAccount()
        val auth = FakeAuthRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        val identities = FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        ok(feature, "signIn(admin)") {{ auth.signIn("admin@example.com", FakeAuthRepository.DEMO_PASSWORD) }}
        val first = ok(feature, "entry after sign-in") {{ identities.loadAccountIdentities() }}
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.ADMIN), EntryRules.resolve(first))
        val again = ok(feature, "entry without a new sign-in") {{ identities.loadAccountIdentities() }}
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.ADMIN), EntryRules.resolve(again))
    }}

    @Test
    fun aWrongPasswordDoesNotChangeTheEntry() = runBlocking<Unit> {{
        val demo = DemoAccount()
        val auth = FakeAuthRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        val identities = FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        auth.signIn("admin@example.com", "wrong")
        val account = ok(feature, "entry") {{ identities.loadAccountIdentities() }}
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.FACULTY), EntryRules.resolve(account))
    }}
}}
''')

r = pathlib.Path("README.txt")
s = r.read_text(encoding="utf-8")
if "دخول الديمو بالبريد" not in s:
    s = s.rstrip("\n") + '''

دخول الديمو بالبريد (بعد جولة ٢٨)
------------------------------------------------------------------------
الهوية الافتراضية بعد تسجيل الدخول بقت بتتبع البريد المكتوب، مش ثابتة. `FakeAuthRepository.signIn` (لما ينجح) بتكتب البريد في `DemoAccount`،
و`FakeIdentityRepository.loadAccountIdentities` بتقراه مرة واحدة (ويتمسح) وتفعّل الهوية المناسبة قبل ما `entry` يقرر الوجهة. مفيش شاشة بتكتب دور.
القاعدة على أجزاء البريد (مفصولة بأي حاجة غير الحروف، يعني `dr.sara@x.com` و`student1@x.com` شغالين و`andrew@x.com` لأ):
• dr / prof / faculty* / doctor* ← هيئة تدريس · admin* ← أدمن · hr / company* ← شركة · student* ← طالب · غير كده ← خريج.
• من غير دخول جديد (فتح التطبيق بجلسة، أو إعادة محاولة بعد خطأ) الهوية الحالية تفضل زي ما هي، والافتراضي الأول لسه هيئة التدريس.
• `entry = MULTIPLE` لسه بيفتح شاشة الهويات، وشاشة الهويات بتعرض كل الهويات وتسمح بالتبديل.
عقد الـ backend ما اتغيّرش: `get_my_identities` بيرجّع الهويات و`default_identity_id` من الحساب نفسه؛ `DemoAccount` ديمو بس وبيتشال مع الباك إند الحقيقي.
تغيّر: `FakeAuthRepository` و`FakeIdentityRepository` خدوا باراميتر `demoAccount` اختياري (الافتراضي كائن جديد)، و`AppContainer` بيدّي الاتنين نفس الكائن.
اختبارات: `DemoAccountTest` جديد، و`EntryViewModelTest` اتزاد فيه اختبارين. مفيش dependency جديدة ولا مفتاح نصوص جديد.
'''
    r.write_text(s, encoding="utf-8"); print("fixed: README.txt")
else: print("already: README.txt")
