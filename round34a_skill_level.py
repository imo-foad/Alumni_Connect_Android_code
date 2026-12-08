#!/usr/bin/env python3
"""
Round 34a: skill level picker on CV suggestions. Run from the project root, after 33d:
    python3 round34a_skill_level.py
The review screen shows the level of each suggested skill and an Edit link that opens a
dialog with the three level chips. The level is stored as a pending edit and is sent to
the server (payload.level, 1/3/5) inside review_cv_suggestions when the review is confirmed.
Saving an edit does NOT accept the suggestion. Experience/credential editing is round 34b.
Idempotent. Static edit only: NOT compiled, NOT tested. No new dependency.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"
if not os.path.exists(MAIN + "/core/platform/ActivityOwner.kt"):
    sys.exit("run this from the project root (the folder that contains app/)")
changed = []


def patch(path, marker, pairs):
    text = open(path, encoding="utf-8").read()
    if marker in text:
        print("already  " + path)
        return
    for old, new in pairs:
        if old not in text:
            sys.exit("PATCH FAILED: anchor not found in " + path + ":\n" + old)
        text = text.replace(old, new, 1)
    open(path, "w", encoding="utf-8").write(text)
    changed.append(path)
    print("patched  " + path)


def put(path, marker, content):
    if os.path.exists(path) and marker in open(path, encoding="utf-8").read():
        print("already  " + path)
        return
    open(path, "w", encoding="utf-8").write(content)
    changed.append(path)
    print("wrote    " + path)


# ---------------------------------------------------------------- domain model
patch(MAIN + "/domain/model/CvFile.kt", "CvSuggestionFields", [
    ("""data class CvSuggestion(
    val id: String,
    val type: CvSuggestionType,
    val title: String,
    val detail: String?,
    val decision: CvSuggestionDecision = CvSuggestionDecision.PENDING
)""",
     """/**
 * الحقول اللي المستخدم يقدر يعدّلها قبل تأكيد المراجعة (جولة ٣٤).
 * الجولة دي (٣٤أ): مستوى المهارة بس. الخبرة والشهادات في ٣٤ب.
 */
data class CvSuggestionFields(
    val level: SkillLevel? = null
)

data class CvSuggestion(
    val id: String,
    val type: CvSuggestionType,
    val title: String,
    val detail: String?,
    val decision: CvSuggestionDecision = CvSuggestionDecision.PENDING,
    val fields: CvSuggestionFields = CvSuggestionFields()
)""")])

# ---------------------------------------------------------------- repository contract
patch(MAIN + "/domain/repository/CvRepository.kt", "editSuggestion", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("""    /**
     * رابط مؤقت (٥ دقايق) لفتح الملف من التخزين الخاص. الافتراضي "مش متاح" (المسار المحاكى
     * مفيهوش ملف حقيقي).
     */""",
     """    /**
     * تعديل حقول اقتراح قبل التأكيد (جولة ٣٤) — بيرجّع المجموعة بعد التعديل.
     * التعديل بيتبعت مع "تأكيد المراجعة" جوّه payload القرار. الافتراضي "مش متاح".
     */
    suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> = AppResult.Failure(AppError.NotFound("cv_file_unavailable"))

    /**
     * رابط مؤقت (٥ دقايق) لفتح الملف من التخزين الخاص. الافتراضي "مش متاح" (المسار المحاكى
     * مفيهوش ملف حقيقي).
     */""")])

# ---------------------------------------------------------------- DTO
patch(MAIN + "/data/remote/dto/CvDtos.kt", "level: Int?", [
    ("""/** اقتراح في الشبكة. */
data class CvSuggestionDto(
    val id: String,
    val type: String,
    val title: String,
    val detail: String?,
    val decision: String
)""",
     """/** اقتراح في الشبكة. [level] مستوى المهارة (١..٥) — بيتملى من الـ payload بعد دمج التعديل. */
data class CvSuggestionDto(
    val id: String,
    val type: String,
    val title: String,
    val detail: String?,
    val decision: String,
    val level: Int? = null
)""")])

# ---------------------------------------------------------------- CvMapper
patch(MAIN + "/data/mapper/CvMapper.kt", "fields = CvSuggestionFields", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("""        title = dto.title,
        detail = dto.detail,
        decision = when (dto.decision) {""",
     """        title = dto.title,
        detail = dto.detail,
        fields = CvSuggestionFields(
            level = dto.level?.toLong()?.let(ProfileRowMapper::levelFromRow)
        ),
        decision = when (dto.decision) {""")])

# ---------------------------------------------------------------- CvRowMapper
patch(MAIN + "/data/mapper/CvRowMapper.kt", "mergedPayload", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("""    fun suggestion(row: Map<String, Any?>, local: CvSuggestionDecision?): CvSuggestionDto? {
        val id = AppRows.text(row, "id") ?: return null
        val payload = MiniJson.asObject(row["payload"]) ?: emptyMap()
        val kind = AppRows.text(row, "kind") ?: return null
""",
     """    fun suggestion(
        row: Map<String, Any?>,
        local: CvSuggestionDecision?,
        edit: CvSuggestionFields? = null
    ): CvSuggestionDto? {
        val id = AppRows.text(row, "id") ?: return null
        val kind = AppRows.text(row, "kind") ?: return null
        val payload = mergedPayload(kind, MiniJson.asObject(row["payload"]) ?: emptyMap(), edit)
"""),
    ("""        return CvSuggestionDto(
            id = id,
            type = type,
            title = title,
            detail = detail,
            decision = when (local) {""",
     """        return CvSuggestionDto(
            id = id,
            type = type,
            title = title,
            detail = detail,
            level = if (type == "skill") AppRows.number(payload, "level")?.toInt() else null,
            decision = when (local) {"""),
    ("""    fun displayName(storagePath: String): String {""",
     """    /**
     * دمج تعديل المستخدم فوق الـ payload الأصلي (جولة ٣٤أ: مستوى المهارة ١/٣/٥).
     * السيرفر بيستبدل الـ payload كله لما يتبعت مع القرار، فلازم يتبعت الأصلي مدموجًا.
     */
    fun mergedPayload(
        kind: String?,
        payload: Map<String, Any?>,
        edit: CvSuggestionFields?
    ): Map<String, Any?> {
        if (edit == null) return payload
        val out = LinkedHashMap(payload)
        if (kind == "SKILL") {
            val level = edit.level
            if (level == null) out.remove("level") else out["level"] = ProfileRowMapper.levelToRow(level)
        }
        return out
    }

    fun displayName(storagePath: String): String {""")])

# ---------------------------------------------------------------- RealCvRepository
patch(MAIN + "/data/repository/RealCvRepository.kt", "FIELDS_INVALID_CODE", [
    ("import com.example.alumni_connect_ai_redesign.core.common.error.AppError\n",
     "import com.example.alumni_connect_ai_redesign.core.common.error.AppError\n"
     "import com.example.alumni_connect_ai_redesign.core.json.MiniJson\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("    private val decisions = HashMap<String, MutableMap<String, CvSuggestionDecision>>()\n",
     "    private val decisions = HashMap<String, MutableMap<String, CvSuggestionDecision>>()\n"
     "    private val edits = HashMap<String, MutableMap<String, CvSuggestionFields>>()\n"),
    ("""    private fun buildSet(cvId: String, fileName: String, rows: List<Map<String, Any?>>): CvSuggestionSet {
        val local = synchronized(lock) { decisions[cvId]?.toMap().orEmpty() }
        val items = rows.mapNotNull { row -> CvRowMapper.suggestion(row, AppRows.text(row, "id")?.let { local[it] }) }
""",
     """    private fun buildSet(cvId: String, fileName: String, rows: List<Map<String, Any?>>): CvSuggestionSet {
        val local = synchronized(lock) { decisions[cvId]?.toMap().orEmpty() }
        val localEdits = synchronized(lock) { edits[cvId]?.toMap().orEmpty() }
        val items = rows.mapNotNull { row ->
            val rowId = AppRows.text(row, "id")
            CvRowMapper.suggestion(row, rowId?.let { local[it] }, rowId?.let { localEdits[it] })
        }
"""),
    ("""    /** Signed URL (5 minutes) for the private object, so the screen can open the file. */""",
     """    /**
     * تعديل مستوى مهارة مقترحة (جولة ٣٤أ). بيتخزن محليًا زي القرارات وبيتبعت جوّه
     * الـ payload مع "تأكيد المراجعة". مفيش تحقق تاني: المستوى قيمة من ثلاثة.
     */
    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> {
        if (!AppRows.isUuid(cvId) || !AppRows.isUuid(suggestionId)) return notFound()
        if (fields.level == null) return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        // جولة ٣٤أ: مستوى المهارة بس اللي بيتعدّل؛ الخبرة والشهادات في ٣٤ب.
        if (AppRows.text(target, "kind") != "SKILL") {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        synchronized(lock) { edits.getOrPut(cvId) { HashMap() }[suggestionId] = fields }
        return AppResult.Success(buildSet(cvId, loaded.first, loaded.second))
    }

    /** Signed URL (5 minutes) for the private object, so the screen can open the file. */"""),
    ("""        val payload = rows.mapNotNull { row ->
            val id = AppRows.text(row, "id") ?: return@mapNotNull null
            when (local[id]) {
                CvSuggestionDecision.ACCEPTED -> mapOf("id" to id, "status" to "CONFIRMED")
                CvSuggestionDecision.REJECTED -> mapOf("id" to id, "status" to "REJECTED")
                else -> null
            }
        }
""",
     """        val localEdits = synchronized(lock) { edits[cvId]?.toMap().orEmpty() }
        val payload = rows.mapNotNull { row ->
            val id = AppRows.text(row, "id") ?: return@mapNotNull null
            when (local[id]) {
                CvSuggestionDecision.ACCEPTED -> {
                    val entry = linkedMapOf<String, Any?>("id" to id, "status" to "CONFIRMED")
                    val edit = localEdits[id]
                    if (edit != null) {
                        // السيرفر بيستبدل الـ payload المخزن بالمبعوث — بنبعت الأصلي مدموجًا بالتعديل.
                        entry["payload"] = CvRowMapper.mergedPayload(
                            AppRows.text(row, "kind"),
                            MiniJson.asObject(row["payload"]) ?: emptyMap(),
                            edit
                        )
                    }
                    entry
                }
                CvSuggestionDecision.REJECTED -> linkedMapOf<String, Any?>("id" to id, "status" to "REJECTED")
                else -> null
            }
        }
"""),
    ("""            synchronized(lock) { chunk.forEach { decisions[cvId]?.remove(it.getValue("id")) } }""",
     """            synchronized(lock) {
                chunk.forEach {
                    val rowId = it.getValue("id") as String
                    decisions[cvId]?.remove(rowId)
                    edits[cvId]?.remove(rowId)
                }
            }"""),
    ("""    private fun forget(cvId: String) {
        synchronized(lock) { decisions.remove(cvId) }
    }""",
     """    private fun forget(cvId: String) {
        synchronized(lock) {
            decisions.remove(cvId)
            edits.remove(cvId)
        }
    }"""),
    ("""        const val EXPERIENCE_REVIEW_CODE = "CV_EXPERIENCE_NEEDS_REVIEW"
""",
     """        const val EXPERIENCE_REVIEW_CODE = "CV_EXPERIENCE_NEEDS_REVIEW"
        const val FIELDS_INVALID_CODE = "cv_fields_invalid"
""")])

# ---------------------------------------------------------------- FakeCvRepository
patch(MAIN + "/data/repository/FakeCvRepository.kt", "FIELDS_INVALID", [
    ("import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper\n",
     "import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper\n"
     "import com.example.alumni_connect_ai_redesign.data.mapper.ProfileRowMapper\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("""    override suspend fun confirmReview(cvId: String): AppResult<Int> = apiCall(dispatchers) {""",
     """    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val level = fields.level ?: throw TransportFailure(TransportError.Validation(FIELDS_INVALID))
        val current = suggestions[cvId].orEmpty()
        if (current.none { it.id == suggestionId }) {
            throw TransportFailure(TransportError.NotFound())
        }
        suggestions = suggestions + (
            cvId to current.map {
                if (it.id == suggestionId) it.copy(level = ProfileRowMapper.levelToRow(level)) else it
            }
            )

        val file = files.firstOrNull { it.id == cvId }
            ?: throw TransportFailure(TransportError.NotFound())
        CvMapper.toDomain(
            CvSuggestionSetDto(
                cv_id = cvId,
                file_name = file.file_name,
                suggestions = suggestions[cvId].orEmpty()
            )
        )
    }

    override suspend fun confirmReview(cvId: String): AppResult<Int> = apiCall(dispatchers) {"""),
    ("""        private const val DECISION_REJECTED = "rejected"
""",
     """        private const val DECISION_REJECTED = "rejected"
        private const val FIELDS_INVALID = "cv_fields_invalid"
""")])

# ---------------------------------------------------------------- ViewModel
patch(MAIN + "/feature/cv/presentation/CvSuggestionsViewModel.kt", "CvEditorState", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("""/** حالة شاشة اقتراحات السيرة (٢٢). */""",
     """/** حالة محرّر اقتراح واحد (جولة ٣٤أ: مستوى المهارة). */
data class CvEditorState(
    val suggestionId: String,
    val type: CvSuggestionType,
    val level: SkillLevel,
    val isSaving: Boolean = false
)

/** حالة شاشة اقتراحات السيرة (٢٢). */"""),
    ("""    /** عدد العناصر المقبولة بعد تأكيد ناجح — الشاشة بتقفل عليه. */
    val confirmedCount: Int? = null
) {""",
     """    /** عدد العناصر المقبولة بعد تأكيد ناجح — الشاشة بتقفل عليه. */
    val confirmedCount: Int? = null,
    /** المحرّر المفتوح حاليًا، ولا null. */
    val editor: CvEditorState? = null
) {"""),
    ("""    fun onConfirm() {""",
     """    /** فتح المحرّر لاقتراح (جولة ٣٤أ: المهارات بس). */
    fun onEditRequested(suggestionId: String) {
        val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId } ?: return
        if (suggestion.type != CvSuggestionType.SKILL) return
        mutableState.update {
            it.copy(
                editor = CvEditorState(
                    suggestionId = suggestion.id,
                    type = suggestion.type,
                    // السيرفر بيفترض ١ (مبتدئ) لما مفيش مستوى متخزن.
                    level = suggestion.fields.level ?: SkillLevel.BEGINNER
                )
            )
        }
    }

    fun onEditorLevelChange(level: SkillLevel) {
        mutableState.update { it.copy(editor = it.editor?.copy(level = level)) }
    }

    fun onEditorDismiss() {
        if (mutableState.value.editor?.isSaving == true) return
        mutableState.update { it.copy(editor = null) }
    }

    /** حفظ التعديل — مش قبول: القرار بيفضل معلّق لحد ما المستخدم يختار قبول أو رفض. */
    fun onEditorSave() {
        val editor = mutableState.value.editor ?: return
        if (editor.isSaving) return
        mutableState.update { it.copy(editor = editor.copy(isSaving = true), actionError = null) }

        viewModelScope.launch {
            when (
                val result = cvRepository.editSuggestion(
                    cvId = cvId,
                    suggestionId = editor.suggestionId,
                    fields = CvSuggestionFields(level = editor.level)
                )
            ) {
                is AppResult.Success -> mutableState.update {
                    it.copy(set = result.value, editor = null, actionError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(editor = it.editor?.copy(isSaving = false), actionError = result.error)
                }
            }
        }
    }

    fun onConfirm() {""")])

# ---------------------------------------------------------------- CvTexts
patch(MAIN + "/feature/cv/presentation/CvTexts.kt", "cvSkillLevelLabelRes", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("    \"cv_file_unavailable\" -> R.string.cv_err_unavailable\n",
     "    \"cv_file_unavailable\" -> R.string.cv_err_unavailable\n"
     "    \"cv_fields_invalid\" -> R.string.cv_err_fields_invalid\n"),
    ("""    CvSuggestionType.COURSE -> R.string.cvs_type_course
}""",
     """    CvSuggestionType.COURSE -> R.string.cvs_type_course
}

/** اسم مستوى المهارة — بنعيد استخدام نصوص شاشة المهارات من غير ما نستورد من feature تانية. */
@StringRes
fun cvSkillLevelLabelRes(level: SkillLevel): Int = when (level) {
    SkillLevel.BEGINNER -> R.string.skills_level_beginner
    SkillLevel.INTERMEDIATE -> R.string.skills_level_intermediate
    SkillLevel.ADVANCED -> R.string.skills_level_advanced
}""")])

# ---------------------------------------------------------------- screen
patch(MAIN + "/feature/cv/presentation/CvSuggestionsScreen.kt", "CvSuggestionEditorDialog", [
    ("import androidx.compose.foundation.layout.height\n",
     "import androidx.compose.foundation.layout.height\n"
     "import androidx.compose.foundation.layout.heightIn\n"),
    ("import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily\n",
     "import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily\n"
     "import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("""        onDecide = viewModel::onDecide,
        onConfirm = viewModel::onConfirm
    )
}""",
     """        onDecide = viewModel::onDecide,
        onConfirm = viewModel::onConfirm,
        onEdit = viewModel::onEditRequested,
        onEditorLevelChange = viewModel::onEditorLevelChange,
        onEditorDismiss = viewModel::onEditorDismiss,
        onEditorSave = viewModel::onEditorSave
    )
}"""),
    ("""    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error""",
     """    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit,
    onEdit: (String) -> Unit,
    onEditorLevelChange: (SkillLevel) -> Unit,
    onEditorDismiss: () -> Unit,
    onEditorSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error"""),
    ("""            set != null -> CvSuggestionsContent(
                state = state,
                set = set,
                onTypeSelected = onTypeSelected,
                onDecide = onDecide,
                onConfirm = onConfirm
            )""",
     """            set != null -> CvSuggestionsContent(
                state = state,
                set = set,
                onTypeSelected = onTypeSelected,
                onDecide = onDecide,
                onConfirm = onConfirm,
                onEdit = onEdit
            )"""),
    ("""            else -> Box(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnScope.CvSuggestionsContent(""",
     """            else -> Box(modifier = Modifier.weight(1f))
        }
    }

    state.editor?.let { editor ->
        CvSuggestionEditorDialog(
            editor = editor,
            onLevelChange = onEditorLevelChange,
            onDismiss = onEditorDismiss,
            onSave = onEditorSave
        )
    }
}

@Composable
private fun ColumnScope.CvSuggestionsContent("""),
    ("""private fun ColumnScope.CvSuggestionsContent(
    state: CvSuggestionsUiState,
    set: CvSuggestionSet,
    onTypeSelected: (CvSuggestionType) -> Unit,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit
) {""",
     """private fun ColumnScope.CvSuggestionsContent(
    state: CvSuggestionsUiState,
    set: CvSuggestionSet,
    onTypeSelected: (CvSuggestionType) -> Unit,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit,
    onEdit: (String) -> Unit
) {"""),
    ("""                    CvSuggestionCard(
                        suggestion = suggestion,
                        enabled = !state.isDeciding,
                        onDecide = onDecide
                    )""",
     """                    CvSuggestionCard(
                        suggestion = suggestion,
                        enabled = !state.isDeciding,
                        onDecide = onDecide,
                        onEdit = onEdit
                    )"""),
    ("""private fun CvSuggestionCard(
    suggestion: CvSuggestion,
    enabled: Boolean,
    onDecide: (String, CvSuggestionDecision) -> Unit
) {""",
     """private fun CvSuggestionCard(
    suggestion: CvSuggestion,
    enabled: Boolean,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onEdit: (String) -> Unit
) {"""),
    ("""                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))""",
     """                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (suggestion.type == CvSuggestionType.SKILL) {
                Text(
                    text = appString(
                        R.string.cvs_level_value,
                        appString(cvSkillLevelLabelRes(suggestion.fields.level ?: SkillLevel.BEGINNER))
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = AppFontFamily.mono,
                        letterSpacing = 0.9.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(
                            role = Role.Button,
                            onClick = { onEdit(suggestion.id) }
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = appString(R.string.cvs_edit),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = AppTokens.Clay
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))""")])

# ---------------------------------------------------------------- editor dialog (new file)
EDITOR = MAIN + "/feature/cv/presentation/CvSuggestionEditor.kt"
put(EDITOR, "CvSuggestionEditorDialog", '''package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel

/**
 * حوار تعديل اقتراح (جولة ٣٤أ: مستوى المهارة).
 *
 * التصميم مفيهوش شاشة تعديل للاقتراحات، فالحوار بيتبع نفس نمط حوارات الملف
 * الشخصي: شرائح `.chip` للمستويات ومساحة لمس ٤٨dp حوالين كل شريحة.
 */
@Composable
fun CvSuggestionEditorDialog(
    editor: CvEditorState,
    onLevelChange: (SkillLevel) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(R.string.cvs_editor_title_skill),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = appString(R.string.skills_level),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkillLevel.entries.forEach { candidate ->
                        // الشريحة ٣٦dp، ومساحة اللمس ٤٨dp حوالينها.
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = { onLevelChange(candidate) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppChip(
                                text = appString(cvSkillLevelLabelRes(candidate)),
                                active = candidate == editor.level,
                                showCheck = candidate == editor.level
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !editor.isSaving) {
                Text(
                    text = appString(R.string.pf_dialog_save),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.pf_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.inkSecondary
                )
            }
        }
    )
}
''')

# ---------------------------------------------------------------- strings
STRINGS = "app/src/main/res/values/strings.xml"
patch(STRINGS, 'name="cvs_edit"', [
    ("</resources>",
     '''    <string name="cvs_edit">Edit</string>
    <string name="cvs_editor_title_skill">Skill level</string>
    <string name="cvs_level_value">Level: %1$s</string>
    <string name="cv_err_fields_invalid">Some details are missing or invalid. Check the fields and try again.</string>
</resources>''')])

STRINGS_AR = "app/src/main/res/values-ar/strings.xml"
patch(STRINGS_AR, 'name="cvs_edit"', [
    ("</resources>",
     '''    <string name="cvs_edit">تعديل</string>
    <string name="cvs_editor_title_skill">مستوى المهارة</string>
    <string name="cvs_level_value">المستوى: %1$s</string>
    <string name="cv_err_fields_invalid">في بيانات ناقصة أو غلط. راجع الحقول وحاول تاني.</string>
</resources>''')])

# ---------------------------------------------------------------- tests: real repository
patch(TEST + "/repository/RealCvRepositoryTest.kt", "aSkillLevelEditIsSentWithTheConfirmPayload", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("""        TerminalReport.step(feature, "incomplete experience")
    }
}""",
     """        TerminalReport.step(feature, "incomplete experience")
    }

    @Test
    fun aSkillLevelEditIsSentWithTheConfirmPayload() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, doc).respond(200, pending)
            .respond(200, doc).respond(200, pending)
            .respond(200, pending)
            .respond(200, \"\"\"{"confirmed":1}\"\"\")
        val repo = repo(transport)

        val edited = TerminalReport.expectSuccess(
            feature, repo.editSuggestion(cv1, s1, CvSuggestionFields(level = SkillLevel.ADVANCED))
        )
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, edited.suggestions[0].fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, edited.suggestions[0].decision)
        TerminalReport.step(feature, "edit stores the level without accepting")

        TerminalReport.expectSuccess(feature, repo.decideSuggestion(cv1, s1, CvSuggestionDecision.ACCEPTED))
        val confirmed = TerminalReport.expectSuccess(feature, repo.confirmReview(cv1))
        TerminalReport.expectEquals(feature, 1, confirmed)
        val body = transport.requests[5].body
        TerminalReport.expectTrue(
            feature,
            body.startsWith("{\\"p_decisions\\":[{\\"id\\":\\"$s1\\",\\"status\\":\\"CONFIRMED\\",\\"payload\\":{"),
            "an edited row carries a payload"
        )
        TerminalReport.expectTrue(feature, body.contains("\\"skill_id\\":\\"KOTLIN\\""), "original payload keys are kept")
        TerminalReport.expectTrue(feature, body.contains("\\"level\\":5"), "the edited level is sent")
        TerminalReport.step(feature, "confirm sends the merged payload")
    }

    @Test
    fun editSuggestionValidatesInput() = runBlocking<Unit> {
        val repo = repo(ScriptedTransport())
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("cv_fields_invalid"),
            failureOf(repo.editSuggestion(cv1, s1, CvSuggestionFields()))
        )
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("cv_not_found"),
            failureOf(repo.editSuggestion("bad-id", s1, CvSuggestionFields(level = SkillLevel.BEGINNER)))
        )
        // جولة ٣٤أ: المهارات بس اللي بتتعدّل.
        val transport = ScriptedTransport().respond(200, doc).respond(200, pending)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("cv_fields_invalid"),
            failureOf(repo(transport).editSuggestion(cv1, s2, CvSuggestionFields(level = SkillLevel.BEGINNER)))
        )
        TerminalReport.step(feature, "edit validation")
    }
}""")])

# ---------------------------------------------------------------- tests: fake repository
patch(TEST + "/repository/FakeCvRepositoryTest.kt", "editSuggestionStoresTheLevel", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("""    @Test
    fun emptyScenarioReturnsNoFiles() = runBlocking<Unit> {""",
     """    @Test
    fun editSuggestionStoresTheLevel() = runBlocking<Unit> {
        val repo = FakeCvRepository(TestDispatchers, latencyMillis = 0L)
        val set = ok(feature, "editSuggestion(skill level)") {
            repo.editSuggestion(
                FakeCvRepository.CV_ACTIVE_ID,
                "sug-sql",
                CvSuggestionFields(level = SkillLevel.ADVANCED)
            )
        }
        val skill = set.suggestions.first { it.id == "sug-sql" }
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, skill.fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, skill.decision)
        TerminalReport.step(feature, "the edit keeps the decision pending")
    }

    @Test
    fun emptyScenarioReturnsNoFiles() = runBlocking<Unit> {"""),
    ("""        failed(feature, "decideSuggestion under ERROR") {
            repo.decideSuggestion("cv-1", "sug-1", CvSuggestionDecision.ACCEPTED)
        }
    }""",
     """        failed(feature, "decideSuggestion under ERROR") {
            repo.decideSuggestion("cv-1", "sug-1", CvSuggestionDecision.ACCEPTED)
        }
        failed(feature, "editSuggestion under ERROR") {
            repo.editSuggestion("cv-1", "sug-1", CvSuggestionFields(level = SkillLevel.ADVANCED))
        }
    }""")])

# ---------------------------------------------------------------- tests: view model
patch(TEST + "/viewmodel/CvSuggestionsViewModelTest.kt", "editingASkillLevelGoesThroughTheEditor", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel\n"),
    ("""    @Test
    fun confirmingReportsTheAcceptedCount() = runTest(dispatcher) {""",
     """    @Test
    fun editingASkillLevelGoesThroughTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val skill = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.SKILL }
        vm.onEditRequested(skill.id)
        val editor = vm.state.value.editor
        TerminalReport.expectTrue(feature, editor != null, "the editor must open")
        TerminalReport.expectEquals(feature, SkillLevel.BEGINNER, editor?.level)

        vm.onEditorLevelChange(SkillLevel.ADVANCED)
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, vm.state.value.editor?.level)

        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "the editor closes after a save")
        val after = vm.state.value.set!!.suggestions.first { it.id == skill.id }
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, after.fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, after.decision)
        TerminalReport.step(feature, "edit -> save keeps the decision pending")
    }

    @Test
    fun dismissingTheEditorClearsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val skill = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.SKILL }
        vm.onEditRequested(skill.id)
        vm.onEditorDismiss()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "dismiss clears the editor")
        TerminalReport.step(feature, "dismiss")
    }

    @Test
    fun confirmingReportsTheAcceptedCount() = runTest(dispatcher) {""")])

# ---------------------------------------------------------------- README (optional)
README = "README.txt"
if os.path.exists(README):
    text = open(README, encoding="utf-8").read()
    if "الجولة ٣٤أ" in text:
        print("already  " + README)
    else:
        text += """
الجولة ٣٤أ — مستوى المهارة في مراجعة الاقتراحات
================================================
- كل مهارة مقترحة بتعرض مستواها (الافتراضي: مبتدئ، زي السيرفر) وسطر "تعديل"
  بيفتح حوار فيه شرائح المستوى الثلاثة.
- التعديل بيتخزن كمسودة محلية وبيتبعت جوّه payload القرار مع "تأكيد المراجعة"
  (level بقيم ١/٣/٥). الصفوف اللي من غير تعديل بتتبعت زي ما هي.
- حفظ التعديل مش قبول: لازم تختار قبول أو رفض بعده.
- تعديل الخبرة والشهادات قبل التأكيد جاي في ٣٤ب.
"""
        open(README, "w", encoding="utf-8").write(text)
        changed.append(README)
        print("patched  " + README)

print("")
print("Done. %d file(s) written. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("  ./gradlew :app:installDebug --no-configuration-cache 2>&1 | grep -E '^e:|BUILD|FAILED' | head")
