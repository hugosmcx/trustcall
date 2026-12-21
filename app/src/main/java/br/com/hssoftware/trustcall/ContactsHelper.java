package br.com.hssoftware.trustcall;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ContactsHelper {

    private ContactsHelper() {
    }

    /**
     * Looks up the stable contact LOOKUP_KEY for an incoming phone number.
     * First tries PhoneLookup (fast indexed match) and falls back to suffix
     * matching on CommonDataKinds.Phone so numbers with/without DDD, country
     * code or carrier prefix (e.g. 0XX) are still matched.
     * Returns null if the number is empty or does not match any contact.
     */
    public static String findContactLookupKey(Context context, String phoneNumber) {
        if (phoneNumber == null) {
            return null;
        }
        String trimmed = phoneNumber.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        String incomingDigits = normalizeDigits(trimmed);
        if (incomingDigits.isEmpty()) {
            return null;
        }

        String lookupKey = findViaPhoneLookup(context, trimmed);
        if (lookupKey != null) {
            return lookupKey;
        }

        return findViaSuffixMatch(context, incomingDigits);
    }

    private static String findViaPhoneLookup(Context context, String phoneNumber) {
        Uri lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
        );
        String[] projection = new String[]{ContactsContract.PhoneLookup.LOOKUP_KEY};

        try (Cursor cursor = context.getContentResolver().query(lookupUri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String lookupKey = cursor.getString(0);
                if (lookupKey != null && !lookupKey.isEmpty()) {
                    return lookupKey;
                }
            }
        } catch (SecurityException | IllegalArgumentException ignored) {
            return null;
        }

        return null;
    }

    private static String findViaSuffixMatch(Context context, String incomingDigits) {
        String[] projection = new String[]{
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        try (Cursor cursor = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                null
        )) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String lookupKey = cursor.getString(0);
                    String contactNumber = cursor.getString(1);
                    if (lookupKey == null || lookupKey.isEmpty()) {
                        continue;
                    }
                    String contactDigits = normalizeDigits(contactNumber);
                    if (numbersMatch(incomingDigits, contactDigits)) {
                        return lookupKey;
                    }
                }
            }
        } catch (SecurityException ignored) {
            return null;
        }

        return null;
    }

    static String normalizeDigits(String phoneNumber) {
        if (phoneNumber == null) {
            return "";
        }
        return phoneNumber.replaceAll("[^0-9]", "");
    }

    static boolean numbersMatch(String incomingDigits, String contactDigits) {
        if (incomingDigits == null || contactDigits == null
                || incomingDigits.isEmpty() || contactDigits.isEmpty()) {
            return false;
        }
        return incomingDigits.endsWith(contactDigits) || contactDigits.endsWith(incomingDigits);
    }

    /**
     * Loads contacts that have at least one phone number, grouped by LOOKUP_KEY
     * and sorted alphabetically by display name.
     */
    public static List<ContactItem> loadContactsWithPhone(Context context) {
        String[] projection = new String[]{
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " COLLATE LOCALIZED ASC";

        Map<String, ContactAccumulator> grouped = new LinkedHashMap<>();

        try (Cursor cursor = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
        )) {
            if (cursor != null) {
                int lookupIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY);
                int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY);
                int numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext()) {
                    String lookupKey = lookupIdx >= 0 ? cursor.getString(lookupIdx) : null;
                    if (lookupKey == null || lookupKey.isEmpty()) {
                        continue;
                    }
                    String displayName = nameIdx >= 0 ? cursor.getString(nameIdx) : null;
                    String number = numberIdx >= 0 ? cursor.getString(numberIdx) : null;

                    ContactAccumulator acc = grouped.get(lookupKey);
                    if (acc == null) {
                        acc = new ContactAccumulator(lookupKey, displayName);
                        grouped.put(lookupKey, acc);
                    } else if ((acc.displayName == null || acc.displayName.isEmpty()) && displayName != null) {
                        acc.displayName = displayName;
                    }
                    acc.addNumber(number);
                }
            }
        } catch (SecurityException ignored) {
            return new ArrayList<>();
        }

        List<ContactItem> items = new ArrayList<>(grouped.size());
        for (ContactAccumulator acc : grouped.values()) {
            items.add(acc.toContactItem());
        }

        Collator collator = Collator.getInstance(Locale.getDefault());
        collator.setStrength(Collator.PRIMARY);
        items.sort((a, b) -> collator.compare(a.getDisplayName(), b.getDisplayName()));

        return items;
    }

    private static final class ContactAccumulator {
        private final String lookupKey;
        private String displayName;
        private String firstNumber;
        private final Set<String> uniqueNormalizedNumbers = new HashSet<>();
        private final StringBuilder allDigits = new StringBuilder();

        ContactAccumulator(String lookupKey, String displayName) {
            this.lookupKey = lookupKey;
            this.displayName = displayName;
        }

        void addNumber(String rawNumber) {
            if (rawNumber == null) {
                return;
            }
            String trimmed = rawNumber.trim();
            if (trimmed.isEmpty()) {
                return;
            }
            String digits = trimmed.replaceAll("[^0-9]", "");
            if (firstNumber == null) {
                firstNumber = trimmed;
            }
            String dedupeKey = digits.isEmpty() ? trimmed : digits;
            if (uniqueNormalizedNumbers.add(dedupeKey) && !digits.isEmpty()) {
                if (allDigits.length() > 0) {
                    allDigits.append(' ');
                }
                allDigits.append(digits);
            }
        }

        ContactItem toContactItem() {
            String safeName = (displayName != null && !displayName.trim().isEmpty())
                    ? displayName.trim()
                    : (firstNumber != null ? firstNumber : lookupKey);

            String preview;
            if (firstNumber == null) {
                preview = "";
            } else if (uniqueNormalizedNumbers.size() > 1) {
                preview = firstNumber + " (+" + (uniqueNormalizedNumbers.size() - 1) + ")";
            } else {
                preview = firstNumber;
            }

            return new ContactItem(lookupKey, safeName, preview, allDigits.toString());
        }
    }
}
