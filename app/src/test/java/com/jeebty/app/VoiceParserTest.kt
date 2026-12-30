package com.jeebty.app

import com.jeebty.app.data.VoiceParser
import com.jeebty.app.data.VoiceResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceParserTest {
    private fun check(text: String, amount: Double, cur: String?, note: String, env: String, income: Boolean = false) =
        assertEquals(text, VoiceResult(amount, cur, note, env, income), VoiceParser.parse(text))

    @Test fun english() {
        check("I paid a hundred lira for bread", 100.0, "SYP", "bread", "أكل")
        check("I paid 100 lira for bread.", 100.0, "SYP", "bread", "أكل")
        check("Spent $25 on a taxi", 25.0, "USD", "taxi", "مواصلات")
        check("Paid 1,500 pounds for electricity", 1500.0, "SYP", "electricity", "فواتير")
        check("two hundred and fifty dollars for rent", 250.0, "USD", "rent", "إيجار")
        check("twenty-five thousand lira for coffee with Sam", 25000.0, "SYP", "coffee Sam", "أكل")
        check("bought shoes for 12.5 bucks", 12.5, "USD", "shoes", "أخرى")
        check("5k lira for groceries", 5000.0, "SYP", "groceries", "أكل")
        check("bread 100", 100.0, null, "bread", "أكل")
        check("I received 500 dollars salary", 500.0, "USD", "salary", "أخرى", true)
        check("I got paid 300 dollars", 300.0, "USD", "", "أخرى", true)
        check("got bread for 100 lira", 100.0, "SYP", "bread", "أكل")
        assertNull(VoiceParser.parse("I bought bread"))
        assertNull(VoiceParser.parse("zero dollars for tea"))
    }

    @Test fun arabicStillWorks() {
        check("دفعت 100 ليرة سعر خبز", 100.0, "SYP", "خبز", "أكل")
        check("دفعت مية ليرة سعر خبز", 100.0, "SYP", "خبز", "أكل")
        check("صرفت خمسين دولار بنزين", 50.0, "USD", "بنزين", "مواصلات")
        check("قبضت ألف وخمسمية دولار راتب", 1500.0, "USD", "راتب", "أخرى", true)
        check("دفعت 25 usd نت", 25.0, "USD", "نت", "فواتير")
    }
}
