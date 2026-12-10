package org.telegram.messenger;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class LocalModSheet {

    public static void show(Context context) {
        boolean ios = LocalModConfig.isIosUiEnabled();
        int bg = ios ? Color.parseColor("#1C1C1E") : Color.parseColor("#18222D");
        int surface = ios ? Color.parseColor("#2C2C2E") : Color.parseColor("#213040");
        int accent = ios ? Color.parseColor("#0A84FF") : Color.parseColor("#5288C1");
        int textPrimary = Color.WHITE;
        int textSecondary = Color.parseColor("#A0AAB5");

        ScrollView scroll = new ScrollView(context);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        int pad = LocalModIosStyle.dp(context, 16f);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(context);
        title.setText("Локальный мод • Звёзды, TON, NFT, iOS");
        title.setTextColor(textPrimary);
        title.setTextSize(18f);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        sp.topMargin = LocalModIosStyle.dp(context, 10f);

        Switch iosSwitch = new Switch(context);
        iosSwitch.setText("Интерфейс в стиле iOS");
        iosSwitch.setTextColor(textPrimary);
        iosSwitch.setChecked(LocalModConfig.isIosUiEnabled());
        iosSwitch.setLayoutParams(sp);
        LocalModIosStyle.applyCard(iosSwitch, surface, Color.TRANSPARENT, 12f);
        root.addView(iosSwitch);

        EditText starsInput = new EditText(context);
        starsInput.setHint("Баланс звёзд");
        starsInput.setText(String.valueOf(LocalModConfig.getStarsBalance()));
        starsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        starsInput.setTextColor(textPrimary);
        starsInput.setHintTextColor(textSecondary);
        starsInput.setLayoutParams(sp);
        LocalModIosStyle.applyCard(starsInput, surface, Color.TRANSPARENT, 12f);
        root.addView(starsInput);

        EditText tonInput = new EditText(context);
        tonInput.setHint("Баланс TON");
        tonInput.setText(String.valueOf(LocalModConfig.getTonBalance()));
        tonInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tonInput.setTextColor(textPrimary);
        tonInput.setHintTextColor(textSecondary);
        tonInput.setLayoutParams(sp);
        LocalModIosStyle.applyCard(tonInput, surface, Color.TRANSPARENT, 12f);
        root.addView(tonInput);

        Button saveBalancesBtn = new Button(context);
        saveBalancesBtn.setText("Сохранить звёзды, TON и iOS-стиль");
        saveBalancesBtn.setTextColor(Color.WHITE);
        saveBalancesBtn.setBackground(LocalModIosStyle.buttonDrawable(context, accent, ios ? 14f : 8f));
        saveBalancesBtn.setLayoutParams(sp);
        root.addView(saveBalancesBtn);

        TextView addHeader = new TextView(context);
        addHeader.setText("Добавить подарок или NFT");
        addHeader.setTextColor(textPrimary);
        addHeader.setTextSize(15f);
        addHeader.setLayoutParams(sp);
        root.addView(addHeader);

        EditText itemNameInput = new EditText(context);
        itemNameInput.setHint("Название (например: Durov Cap)");
        itemNameInput.setTextColor(textPrimary);
        itemNameInput.setHintTextColor(textSecondary);
        itemNameInput.setLayoutParams(sp);
        LocalModIosStyle.applyCard(itemNameInput, surface, Color.TRANSPARENT, 12f);
        root.addView(itemNameInput);

        Spinner typeSpinner = new Spinner(context);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(context, android.R.R.layout.simple_spinner_dropdown_item, new String[]{"NFT", "GIFT"});
        typeSpinner.setAdapter(typeAdapter);
        typeSpinner.setBackground(LocalModIosStyle.buttonDrawable(context, surface, 12f));
        typeSpinner.setLayoutParams(sp);
        root.addView(typeSpinner);

        EditText rarityInput = new EditText(context);
        rarityInput.setHint("Редкость (Rare / Epic / Unique)");
        rarityInput.setText("Unique");
        rarityInput.setTextColor(textPrimary);
        rarityInput.setHintTextColor(textSecondary);
        rarityInput.setLayoutParams(sp);
        LocalModIosStyle.applyCard(rarityInput, surface, Color.TRANSPARENT, 12f);
        root.addView(rarityInput);

        Button addItemBtn = new Button(context);
        addItemBtn.setText("Добавить предмет");
        addItemBtn.setTextColor(Color.WHITE);
        addItemBtn.setBackground(LocalModIosStyle.buttonDrawable(context, surface, ios ? 14f : 8f));
        addItemBtn.setLayoutParams(sp);
        root.addView(addItemBtn);

        List<LocalModConfig.ModItem> currentItems = LocalModConfig.getItems();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < currentItems.size(); i++) {
            LocalModConfig.ModItem it = currentItems.get(i);
            labels.add((i + 1) + ". [" + it.type + "] " + it.title + " (" + it.rarity + ")");
        }
        TextView invView = new TextView(context);
        invView.setText("Инвентарь (" + currentItems.size() + "):\n" + (labels.isEmpty() ? "пусто" : android.text.TextUtils.join("\n", labels)));
        invView.setTextColor(textSecondary);
        invView.setTextSize(12f);
        invView.setLayoutParams(sp);
        root.addView(invView);

        Button transferBtn = new Button(context);
        transferBtn.setText("Открыть окно передачи TON / подарков / NFT");
        transferBtn.setTextColor(Color.WHITE);
        transferBtn.setBackground(LocalModIosStyle.buttonDrawable(context, accent, ios ? 14f : 8f));
        transferBtn.setLayoutParams(sp);
        root.addView(transferBtn);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(scroll)
                .create();

        saveBalancesBtn.setOnClickListener(v -> {
            LocalModConfig.setIosUiEnabled(iosSwitch.isChecked());
            try {
                LocalModConfig.setStarsBalance(Long.parseLong(starsInput.getText().toString().trim()));
            } catch (Exception ignored) {}
            try {
                LocalModConfig.setTonBalance(Double.parseDouble(tonInput.getText().toString().trim().replace(",", ".")));
            } catch (Exception ignored) {}
            Toast.makeText(context, "Сохранено", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        addItemBtn.setOnClickListener(v -> {
            String name = itemNameInput.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(context, "Введи название предмета", Toast.LENGTH_SHORT).show();
                return;
            }
            String type = typeSpinner.getSelectedItem().toString();
            String rarity = rarityInput.getText().toString().trim();
            if (rarity.isEmpty()) rarity = "Common";
            LocalModConfig.addItem(name, type, rarity);
            Toast.makeText(context, "Добавлено: " + name, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            show(context);
        });

        transferBtn.setOnClickListener(v -> {
            dialog.dismiss();
            LocalModTransferDialog.show(context, "");
        });

        dialog.show();
    }
}
