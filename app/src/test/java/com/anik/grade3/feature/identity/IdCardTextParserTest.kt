package com.anik.grade3.feature.identity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdCardTextParserTest {

    @Test
    fun parseEnglishIdCard_extractsCompanyAndFields() {
        val lines = listOf(
            "Anik Apparels Limited",
            "IDENTITY CARD",
            "Name: Md. Rahim Uddin",
            "ID No: EMP-2045",
            "Designation: Senior Operator",
            "Department: Sewing",
            "Section: Knit A",
            "Line: 12",
            "Blood Group: B+",
            "Joining Date: 01/03/2023",
            "Mobile: 01712-345678",
            "Address: Savar, Dhaka"
        )
        val parsed = IdCardTextParser.parse(lines, enginesUsed = "ML Kit (English)")
        assertEquals("Anik Apparels Limited", parsed.companyName)
        assertEquals("Md. Rahim Uddin", parsed.name)
        assertEquals("EMP-2045", parsed.employeeId)
        assertEquals("Senior Operator", parsed.designation)
        assertEquals("Sewing", parsed.department)
        assertEquals("Knit A", parsed.section)
        assertEquals("12", parsed.line)
        assertEquals("B+", parsed.bloodGroup)
        assertEquals("01/03/2023", parsed.joiningDate)
        assertEquals("01712345678", parsed.phone)
        assertEquals("Savar, Dhaka", parsed.address)
    }

    @Test
    fun parseBengaliIdCard_extractsLabelsAndBengaliDigitsPhone() {
        val lines = listOf(
            "পদ্মা ফ্যাশন লিমিটেড",
            "নাম: করিম মিয়া",
            "আইডি নং: ৯০১২",
            "পদবি: অপারেটর",
            "বিভাগ: ফিনিশিং",
            "সেকশন: বি",
            "লাইন: ৩",
            "রক্তের গ্রুপ: O+",
            "যোগদানের তারিখ: ১০/০৫/২০২৪",
            "মোবাইল: ০১৮১২৩৪৫৬৭৮",
            "ঠিকানা: গাজীপুর, ঢাকা"
        )
        val parsed = IdCardTextParser.parse(lines, enginesUsed = "Tesseract (ben+eng)")
        assertEquals("পদ্মা ফ্যাশন লিমিটেড", parsed.companyName)
        assertEquals("করিম মিয়া", parsed.name)
        assertEquals("৯০১২", parsed.employeeId)
        assertEquals("অপারেটর", parsed.designation)
        assertEquals("ফিনিশিং", parsed.department)
        assertEquals("বি", parsed.section)
        assertEquals("৩", parsed.line)
        assertEquals("O+", parsed.bloodGroup)
        assertEquals("১০/০৫/২০২৪", parsed.joiningDate)
        assertEquals("01812345678", parsed.phone)
        assertEquals("গাজীপুর, ঢাকা", parsed.address)
    }

    @Test
    fun parseUnclearCompany_leavesCompanyBlankAndOffersCandidates() {
        val lines = listOf(
            "SUNRISE ENTERPRISE",
            "Name: Hasan",
            "ID: 101"
        )
        val parsed = IdCardTextParser.parse(lines)
        assertEquals("", parsed.companyName)
        assertTrue(parsed.companyCandidates.contains("SUNRISE ENTERPRISE"))
        assertEquals("Hasan", parsed.name)
        assertEquals("101", parsed.employeeId)
    }

    @Test
    fun parseEmptyLines_inventsNothing() {
        val parsed = IdCardTextParser.parse(emptyList())
        assertEquals("", parsed.companyName)
        assertEquals("", parsed.name)
        assertEquals("", parsed.employeeId)
        assertEquals("", parsed.phone)
        assertEquals(false, parsed.hasAnyField())
    }
}
