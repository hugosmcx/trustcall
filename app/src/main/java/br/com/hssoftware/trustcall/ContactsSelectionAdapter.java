package br.com.hssoftware.trustcall;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public class ContactsSelectionAdapter extends RecyclerView.Adapter<ContactsSelectionAdapter.ViewHolder> {

    public interface OnSelectionChangedListener {
        void onSelectionChanged(Set<String> selectedLookupKeys);
    }

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final List<ContactItem> allContacts = new ArrayList<>();
    private final List<ContactItem> filteredContacts = new ArrayList<>();
    private final Set<String> selectedKeys = new HashSet<>();
    private final OnSelectionChangedListener listener;
    private String currentQuery = "";

    public ContactsSelectionAdapter(OnSelectionChangedListener listener) {
        this.listener = listener;
    }

    public void setContacts(List<ContactItem> contacts) {
        allContacts.clear();
        if (contacts != null) {
            allContacts.addAll(contacts);
        }
        applyFilter();
    }

    public void setSelectedKeys(Set<String> keys) {
        selectedKeys.clear();
        if (keys != null) {
            selectedKeys.addAll(keys);
        }
        notifyDataSetChanged();
    }

    public Set<String> getSelectedKeys() {
        return new HashSet<>(selectedKeys);
    }

    public void filter(String query) {
        currentQuery = query != null ? query.trim() : "";
        applyFilter();
    }

    public int getFilteredCount() {
        return filteredContacts.size();
    }

    public int getTotalCount() {
        return allContacts.size();
    }

    private void applyFilter() {
        filteredContacts.clear();
        if (currentQuery.isEmpty()) {
            filteredContacts.addAll(allContacts);
        } else {
            String normalizedQuery = normalizeText(currentQuery);
            String queryDigits = currentQuery.replaceAll("[^0-9]", "");
            for (ContactItem item : allContacts) {
                String normalizedName = normalizeText(item.getDisplayName());
                boolean matchesName = normalizedName.contains(normalizedQuery);
                boolean matchesDigits = !queryDigits.isEmpty() && item.getDigitsIndex().contains(queryDigits);
                if (matchesName || matchesDigits) {
                    filteredContacts.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    private static String normalizeText(String input) {
        if (input == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(decomposed).replaceAll("").toLowerCase(Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contato, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ContactItem item = filteredContacts.get(position);
        holder.textName.setText(item.getDisplayName());

        String phonePreview = item.getPhonePreview();
        if (phonePreview == null || phonePreview.isEmpty()) {
            holder.textPhone.setVisibility(View.GONE);
        } else {
            holder.textPhone.setVisibility(View.VISIBLE);
            holder.textPhone.setText(phonePreview);
        }

        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(selectedKeys.contains(item.getLookupKey()));

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            updateSelection(item.getLookupKey(), isChecked);
        });

        holder.itemView.setOnClickListener(v -> {
            holder.checkBox.setChecked(!holder.checkBox.isChecked());
        });
    }

    private void updateSelection(String lookupKey, boolean selected) {
        boolean changed;
        if (selected) {
            changed = selectedKeys.add(lookupKey);
        } else {
            changed = selectedKeys.remove(lookupKey);
        }
        if (changed && listener != null) {
            listener.onSelectionChanged(new HashSet<>(selectedKeys));
        }
    }

    @Override
    public int getItemCount() {
        return filteredContacts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final CheckBox checkBox;
        final TextView textName;
        final TextView textPhone;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.checkBoxContato);
            textName = itemView.findViewById(R.id.textViewNomeContato);
            textPhone = itemView.findViewById(R.id.textViewTelefoneContato);
        }
    }
}
