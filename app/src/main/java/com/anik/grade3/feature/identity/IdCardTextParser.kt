package com.anik.grade3.feature.identity

/**
 * Result of parsing offline OCR text lines from an employee ID card (front or back).
 * All fields default to empty strings; nothing is ever invented.
 */
data class ParsedIdCard(
    val companyName: String = "",
    val companyCandidates: List<String> = emptyList(),
    val name: String = "",
    val employeeId: String = "",
    val designation: String = "",
    val department: String = "",
    val section: String = "",
    val line: String = "",
    val bloodGroup: String = "",
    val joiningDate: String = "",
    val phone: String = "",
    val address: String = "",
    val rawText: String = "",
    val enginesUsed: String = ""
) {
    fun hasAnyField(): Boolean =
        listOf(
            companyName, name, employeeId, designation, department,
            section, line, bloodGroup, joiningDate, phone, address
        ).any { it.isNotBlank() } || companyCandidates.isNotEmpty()
}

/**
 * Pure-Kotlin ID card text parser supporting both English and Bengali labels.
 * Zero Android dependencies so it can be unit tested directly.
 */
object IdCardTextParser {

    private val COMPANY_KEYWORDS = listOf(
        "ltd", "limited", "apparels", "apparel", "garments", "garment",
        "fashion", "fashions", "textile", "textiles", "knitwear", "knit",
        "composite", "industries", "industry", "group", "mills", "corporation",
        "লিমিটেড", "গার্মেন্টস", "অ্যাপারেলস", "ফ্যাশন", "টেক্সটাইল",
        "নিটওয়্যার", "নিট", "কম্পোজিট", "ইন্ডাস্ট্রিজ", "গ্রুপ", "মিলস"
    )

    private val BLOOD_REGEX = Regex(
        """(?i)(?:blood\s*(?:group|gr\.?)?\s*[:\-]?\s*)?(?<![A-Za-z0-9])(AB|A|B|O)\s*([+\-])(?:\s*ve)?(?![A-Za-z0-9])"""
    )

    private val PHONE_REGEX = Regex("""(?:\+?880|0)1[3-9]\d{8}""")

    private val DATE_REGEX = Regex(
        """(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{4}[/\-.]\d{1,2}[/\-.]\d{1,2}|\d{1,2}\s+[A-Za-z]{3,9}[,\s]+\d{4})"""
    )

    fun parse(rawLines: List<String>, enginesUsed: String = ""): ParsedIdCard {
        val lines = rawLines
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.length >= 2 }
            .distinct()

        if (lines.isEmpty()) {
            return ParsedIdCard(enginesUsed = enginesUsed)
        }

        // 1. Company name & candidate headings
        val keywordMatches = lines.filter { line ->
            val lower = line.lowercase()
            COMPANY_KEYWORDS.any { kw -> lower.contains(kw) }
        }
        val topCandidates = lines.take(3).filter { line ->
            !isLikelyFieldLabel(line) &&
                !line.lowercase().contains("identity card") &&
                !line.lowercase().contains("id card") &&
                !line.contains("পরিচয়পত্র") &&
                !line.contains("আইডি কার্ড") &&
                line.length in 4..80
        }
        val companyCandidates = (keywordMatches + topCandidates).distinct().take(5)
        val confidentCompany = keywordMatches.firstOrNull().orEmpty()

        // 2. Field extraction by label
        val name = extractLabeledValue(lines, listOf("employee name", "emp name", "full name", "name", "নাম"))
        val employeeId = extractLabeledValue(
            lines,
            listOf("id no", "id number", "emp id", "employee id", "card no", "staff id", "id", "আইডি নং", "আইডি নম্বর", "কার্ড নং", "আইডি")
        )
        val designation = extractLabeledValue(lines, listOf("designation", "desig", "post", "পদবি", "পদবী"))
        val department = extractLabeledValue(lines, listOf("department", "dept", "বিভাগ"))
        val section = extractLabeledValue(lines, listOf("section", "sec", "সেকশন"))
        val lineVal = extractLabeledValue(lines, listOf("line no", "line", "লাইন নং", "লাইন"))
        val joiningDate = extractLabeledValue(
            lines,
            listOf("date of joining", "joining date", "join date", "doj", "যোগদানের তারিখ", "যোগদান")
        ).ifBlank {
            lines.firstOrNull { l ->
                val lower = l.lowercase()
                (lower.contains("join") || lower.contains("doj") || l.contains("যোগদান")) &&
                    DATE_REGEX.containsMatchIn(bengaliToAsciiDigits(l))
            }?.let { DATE_REGEX.find(bengaliToAsciiDigits(it))?.value }.orEmpty()
        }

        // 3. Blood group
        val bloodLabeled = extractLabeledValue(lines, listOf("blood group", "blood gr", "blood", "রক্তের গ্রুপ", "রক্ত"))
        val bloodGroup = extractBloodGroup(bloodLabeled)
            .ifBlank {
                lines.firstNotNullOfOrNull { l ->
                    val lower = l.lowercase()
                    if (lower.contains("blood") || l.contains("রক্ত") ||
                        Regex("""^\s*(AB|A|B|O)\s*[+\-](?:\s*ve)?\s*$""", RegexOption.IGNORE_CASE).matches(l)
                    ) {
                        extractBloodGroup(l).takeIf { it.isNotBlank() }
                    } else null
                }.orEmpty()
            }

        // 4. Phone number
        val phoneLabeled = extractLabeledValue(lines, listOf("mobile", "phone", "mob", "cell", "contact", "মোবাইল নং", "মোবাইল", "ফোন"))
        val phone = extractPhone(phoneLabeled)
            .ifBlank {
                lines.firstNotNullOfOrNull { l -> extractPhone(l).takeIf { it.isNotBlank() } }.orEmpty()
            }

        // 5. Address (may span 1-2 lines after label)
        val address = extractAddress(lines)

        return ParsedIdCard(
            companyName = confidentCompany,
            companyCandidates = companyCandidates,
            name = name,
            employeeId = employeeId,
            designation = designation,
            department = department,
            section = section,
            line = lineVal,
            bloodGroup = bloodGroup,
            joiningDate = joiningDate,
            phone = phone,
            address = address,
            rawText = lines.joinToString("\n"),
            enginesUsed = enginesUsed
        )
    }

    private fun isLikelyFieldLabel(line: String): Boolean {
        val lower = line.lowercase()
        val prefixes = listOf(
            "name", "id", "card", "desig", "dept", "department", "section", "line",
            "blood", "join", "doj", "mobile", "phone", "address",
            "নাম", "আইডি", "পদবি", "পদবী", "বিভাগ", "সেকশন", "লাইন", "রক্ত", "যোগদান", "মোবাইল", "ঠিকানা"
        )
        return prefixes.any { lower.startsWith("$it:") || lower.startsWith("$it :") || lower.startsWith("$it -") }
    }

    private fun extractLabeledValue(lines: List<String>, labels: List<String>): String {
        for (i in lines.indices) {
            val raw = lines[i]
            val lower = raw.lowercase()
            for (label in labels) {
                val escaped = Regex.escape(label)
                val regex = Regex("""^$escaped\s*[:\-–=]\s*(.+)$""", RegexOption.IGNORE_CASE)
                val match = regex.find(raw)
                if (match != null) {
                    val value = match.groupValues[1].trim()
                    if (value.isNotBlank()) return value
                }
                // Label alone on this line, value on the next line
                if (lower == label || lower == "$label:" || lower == "$label :") {
                    val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                    if (next.isNotBlank() && !isLikelyFieldLabel(next)) return next
                }
            }
        }
        return ""
    }

    private fun extractAddress(lines: List<String>): String {
        val labels = listOf("present address", "permanent address", "address", "addr", "বর্তমান ঠিকানা", "স্থায়ী ঠিকানা", "ঠিকানা")
        for (i in lines.indices) {
            val raw = lines[i]
            for (label in labels) {
                val regex = Regex("""^${Regex.escape(label)}\s*[:\-–=]\s*(.*)$""", RegexOption.IGNORE_CASE)
                val match = regex.find(raw)
                if (match != null) {
                    val parts = mutableListOf<String>()
                    val first = match.groupValues[1].trim()
                    if (first.isNotBlank()) parts.add(first)
                    val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                    if (next.isNotBlank() && !isLikelyFieldLabel(next) && !PHONE_REGEX.containsMatchIn(bengaliToAsciiDigits(next))) {
                        parts.add(next)
                    }
                    if (parts.isNotEmpty()) return parts.joinToString(", ")
                }
            }
        }
        return ""
    }

    private fun extractBloodGroup(input: String): String {
        if (input.isBlank()) return ""
        val match = BLOOD_REGEX.find(input) ?: return ""
        return "${match.groupValues[1].uppercase()}${match.groupValues[2]}"
    }

    private fun extractPhone(input: String): String {
        if (input.isBlank()) return ""
        val normalized = bengaliToAsciiDigits(input).replace(Regex("""[\s\-()]"""), "")
        return PHONE_REGEX.find(normalized)?.value.orEmpty()
    }

    fun bengaliToAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                    '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
