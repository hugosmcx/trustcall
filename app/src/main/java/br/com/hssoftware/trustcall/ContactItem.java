package br.com.hssoftware.trustcall;

public class ContactItem {

    private final String lookupKey;
    private final String displayName;
    private final String phonePreview;
    private final String digitsIndex;

    public ContactItem(String lookupKey, String displayName, String phonePreview, String digitsIndex) {
        this.lookupKey = lookupKey;
        this.displayName = displayName;
        this.phonePreview = phonePreview;
        this.digitsIndex = digitsIndex;
    }

    public String getLookupKey() {
        return lookupKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPhonePreview() {
        return phonePreview;
    }

    public String getDigitsIndex() {
        return digitsIndex;
    }
}
