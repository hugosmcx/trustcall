package br.com.hssoftware.trustcall;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ContactsHelperTest {

    @Test
    public void normalizeDigits_removesFormattingCharacters() {
        assertEquals("5511999998888", ContactsHelper.normalizeDigits("+55 (11) 99999-8888"));
        assertEquals("", ContactsHelper.normalizeDigits(null));
        assertEquals("", ContactsHelper.normalizeDigits("abc-()"));
    }

    @Test
    public void numbersMatch_matchesBrazilianFormatsWithSuffix() {
        // Incoming with country code vs contact saved without DDD
        assertTrue(ContactsHelper.numbersMatch("5511999998888", "999998888"));
        // Incoming with carrier prefix 021 vs contact saved with +55
        assertTrue(ContactsHelper.numbersMatch("02111999998888", "11999998888"));
        // Contact saved with +55 vs incoming local with DDD
        assertTrue(ContactsHelper.numbersMatch("11999998888", "5511999998888"));
        // Exact match
        assertTrue(ContactsHelper.numbersMatch("11999998888", "11999998888"));
    }

    @Test
    public void numbersMatch_rejectsEmptyOrDifferentNumbers() {
        assertFalse(ContactsHelper.numbersMatch("", "999998888"));
        assertFalse(ContactsHelper.numbersMatch("999998888", ""));
        assertFalse(ContactsHelper.numbersMatch(null, "999998888"));
        assertFalse(ContactsHelper.numbersMatch("11999998888", null));
        assertFalse(ContactsHelper.numbersMatch("11999998888", "11999997777"));
    }
}
