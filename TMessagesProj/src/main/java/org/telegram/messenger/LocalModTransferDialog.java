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
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class LocalModTransferDialog {

    public static void show(Context context, String defaultRecipient) {
        boolean ios = LocalModConfig.isIosUiEnabled();
        int bg = ios ? Color.parseColor("#1C1C1E") : Color.parseColor("#18222D");
        int surface = ios ? Color.parseColor("#2C2C2E") : Color.parseColor("#213040");
        int accent = ios ? Color.parseColor("#0A84FF") : Color.parseColor("#5288C1");
        int textPrimary = Color.WHITE;
        int textSecondary = Color.parseColor("#A0AAB5");

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        int pad = LocalModIosStyle.dp(context, 16f);
        root.setPadding(pad, pad, pad, pad);

        TextView header = new TextView(context);
        header.setText(ios ? "Передача • iOS Style" : "Передача TON / Подарков / NFT");
        header.setTextColor(textPrimary);
        header.setTextSize(18f);
        header.setGravity(Gravity.CENTER);
        root.addView(header);

        TextView balanceView = new TextView(context);
        balanceView.setText("Баланс: ⭐ " + LocalModConfig.getStarsBalance() + "  |  💎 " + LocalModConfig.getTonBalance() + " TON");
        balanceView.setTextColor(textSecondary);
        balanceView.setTextSize(13f);
        balanceView.setGravity(Gravity.CENTER);
        balanceView.setPadding(0, LocalModIosStyle.dp(context, 6f), 0, LocalModIosStyle.dp(context, 12f));
        root.addView(balanceView);

        EditText recipientInput = new EditText(context);
        recipientInput.setHint("Кому (@username или имя)");
        recipientInput.setText(defaultRecipient != null ? defaultRecipient : "");
        recipientInput.setTextColor(textPrimary);
        recipientInput.setHintTextColor(textSecondary);
        LocalModIosStyle.applyCard(recipientInput, surface, Color.TRANSPARENT, 12f);
        root.addView(recipientInput);

        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        sp.topMargin = LocalModIosStyle.dp(context, 10f);

        String[] modes = {
                "Передать TON",
                "Передать / Подарить предмет (Gift / NFT)",
                "Подарить за Звёзды"
        };
        Spinner modeSpinner = new Spinner(context);
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<>(context, android.R.R.layout.simple_spinner_dropdown_item, modes);
        modeSpinner.setAdapter(modeAdapter);
        modeSpinner.setBackground(LocalModIosStyle.buttonDrawable(context, surface, 12f));
        modeSpinner.setLayoutParams(sp);
        root.addView(modeSpinner);

        EditText amountInput = new EditText(context);
        amountInput.setHint("Сумма TON или Звёзд (например: 5 или 250)");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amountInput.setTextColor(textPrimary);
        amountInput.setHintTextColor(textSecondary);
        amountInput.setLayoutParams(sp);
        LocalModIosStyle.applyCard(amountInput, surface, Color.TRANSPARENT, 12f);
        root.addView(amountInput);

        List<LocalModConfig.ModItem> items = LocalModConfig.getItems();
        List<String> itemLabels = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            LocalModConfig.ModItem it = items.get(i);
            itemLabels.add((i + 1) + ". [" + it.type + "] " + it.title + " (" + it.rarity + ")");
        }
        if (itemLabels.isEmpty()) {
            itemLabels.add("Нет предметов в инвентаре");
        }

        Spinner itemSpinner = new Spinner(context);
        ArrayAdapter<String> itemAdapter = new ArrayAdapter<>(context, android.R.R.layout.simple_spinner_dropdown_item, itemLabels);
        itemSpinner.setAdapter(itemAdapter);
        itemSpinner.setBackground(LocalModIosStyle.buttonDrawable(context, surface, 12f));
        itemSpinner.setLayoutParams(sp);
        root.addView(itemSpinner);

        Button sendBtn = new Button(context);
        sendBtn.setText("Отправить / Подарить");
        sendBtn.setTextColor(Color.WHITE);
        sendBtn.setBackground(LocalModIosStyle.buttonDrawable(context, accent, ios ? 14f : 8f));
        sendBtn.setLayoutParams(sp);
        root.addView(sendBtn);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        sendBtn.setOnClickListener(v -> {
            String target = recipientInput.getText().toString().trim();
            if (target.isEmpty()) {
                target = "Пользователь";
            }
            int mode = modeSpinner.getSelectedItemPosition();
            String amtText = amountInput.getText().toString().trim().replace(",", ".");

            if (mode == 0) {
                double tonAmt;
                try {
                    tonAmt = Double.parseDouble(amtText);
                } catch (Exception e) {
                    Toast.makeText(context, "Введи корректную сумму TON", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!LocalModConfig.spendTon(tonAmt)) {
                    Toast.makeText(context, "Недостаточно TON или неверная сумма", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(context, "Отправлено " + tonAmt + " TON → " + target, Toast.LENGTH_LONG).show();
                dialog.dismiss();
            } else if (mode == 1) {
                int idx = itemSpinner.getSelectedItemPosition();
                if (items.isEmpty() || !LocalModConfig.removeItemByIndex(idx)) {
                    Toast.makeText(context, "Нет доступного подарка или NFT", Toast.LENGTH_SHORT).show();
                    return;
                }
                LocalModConfig.ModItem sent = items.get(idx);
                Toast.makeText(context, "Передан [" + sent.type + "] " + sent.title + " → " + target, Toast.LENGTH_LONG).show();
                dialog.dismiss();
            } else {
                long starsAmt;
                try {
                    starsAmt = Long.parseLong(amtText);
                } catch (Exception e) {
                    Toast.makeText(context, "Введи число звёзд", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (starsAmt <= 0 || LocalModConfig.getStarsBalance() < starsAmt) {
                    Toast.makeText(context, "Недостаточно звёзд или неверное число", Toast.LENGTH_SHORT).show();
                    return;
                }
                LocalModConfig.spendStars(starsAmt);
                Toast.makeText(context, "Подарено за ⭐ " + starsAmt + " → " + target, Toast.LENGTH_LONG).show();
                dialog.dismiss();
            }
        });

        dialog.show();
    }
}
