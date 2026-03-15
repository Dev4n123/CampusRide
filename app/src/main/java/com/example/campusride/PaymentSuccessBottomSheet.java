package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class PaymentSuccessBottomSheet extends BottomSheetDialogFragment {

    private double  amount;
    private String  studentId;
    private boolean isTempBus; // ✅ routes to correct screen after success

    // ✅ Original — keeps backward compatibility for any other callers
    public static PaymentSuccessBottomSheet newInstance(double amount,
                                                        String studentId) {
        return newInstance(amount, studentId, false);
    }

    // ✅ New — used by UpiPinActivity, passes isTempBus flag
    public static PaymentSuccessBottomSheet newInstance(double amount,
                                                        String studentId,
                                                        boolean isTempBus) {
        PaymentSuccessBottomSheet sheet = new PaymentSuccessBottomSheet();
        Bundle args = new Bundle();
        args.putDouble("AMOUNT",      amount);
        args.putString("STUDENT_ID",  studentId);
        args.putBoolean("IS_TEMP_BUS", isTempBus);
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NORMAL, R.style.PaymentSuccessBottomSheetStyle);
        if (getArguments() != null) {
            amount    = getArguments().getDouble("AMOUNT", 0);
            studentId = getArguments().getString("STUDENT_ID");
            isTempBus = getArguments().getBoolean("IS_TEMP_BUS", false); // ✅
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_payment_success,
                container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Expand fully, not half-peek
        BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
        if (dialog != null) {
            View bottomSheet = dialog.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<View> behavior =
                        BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
                behavior.setHideable(false);
            }
        }

        // Show amount paid
        TextView tvAmount = view.findViewById(R.id.tvSuccessAmount);
        if (tvAmount != null)
            tvAmount.setText("₹" + String.format("%.0f", amount)
                    + " paid successfully");

        // Bounce animation on tick circle
        View circleCheck = view.findViewById(R.id.circleCheck);
        if (circleCheck != null)
            circleCheck.startAnimation(
                    AnimationUtils.loadAnimation(requireContext(),
                            R.anim.bounce_in));

        // ✅ After 2.5s — go to correct dashboard based on isTempBus
        new Handler().postDelayed(() -> {
            if (!isAdded()) return;

            Intent intent;
            if (isTempBus) {
                // ✅ Temp bus payment — go back to temp bus dashboard
                // PAYMENT_SUCCESS=true triggers fee card to hide
                intent = new Intent(requireContext(),
                        StudentCurrentTempBusActivity.class);
            } else {
                // Regular bus payment — go back to normal bus dashboard
                intent = new Intent(requireContext(),
                        StudentCurrentBusActivity.class);
            }

            intent.putExtra("PAYMENT_SUCCESS", true);
            intent.putExtra("AMOUNT",          amount);
            intent.putExtra("USER_ID",         studentId);
            // ✅ Clears PaymentActivity + UpiPinActivity from back stack
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP);

            startActivity(intent);
            dismiss();
            if (getActivity() != null) getActivity().finish();
        }, 2500);
    }
}