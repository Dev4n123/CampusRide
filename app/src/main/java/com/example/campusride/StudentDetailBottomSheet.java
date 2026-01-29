package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class StudentDetailBottomSheet extends BottomSheetDialogFragment {

    private static final String KEY_NAME = "name";
    private static final String KEY_REG = "reg";
    private static final String KEY_BUS = "bus";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_PAYMENT = "payment";
    private static final String KEY_ID_STATUS = "id_status";

    // REQUIRED empty constructor
    public StudentDetailBottomSheet() { }

    // ✅ SAFE data passing
    public static StudentDetailBottomSheet newInstance(StudentModel s) {

        StudentDetailBottomSheet sheet = new StudentDetailBottomSheet();

        Bundle b = new Bundle();
        b.putString(KEY_NAME, s.getName());
        b.putString(KEY_REG, s.getRegisterNo());
        b.putString(KEY_BUS, s.getBusNumber());
        b.putString(KEY_PHONE, s.getPhone());
        b.putString(KEY_PAYMENT, s.getPaymentStatus());
        b.putString(KEY_ID_STATUS, s.getIdStatus());

        sheet.setArguments(b);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.sheet_student_detail, container, false);

        Bundle b = getArguments();
        if (b != null) {
            ((TextView) v.findViewById(R.id.tvName))
                    .setText(b.getString(KEY_NAME));

            ((TextView) v.findViewById(R.id.tvReg))
                    .setText(b.getString(KEY_REG));

            ((TextView) v.findViewById(R.id.tvBus))
                    .setText(b.getString(KEY_BUS));

            ((TextView) v.findViewById(R.id.tvPhone))
                    .setText(b.getString(KEY_PHONE));

            ((TextView) v.findViewById(R.id.tvFee))
                    .setText(b.getString(KEY_PAYMENT));

            ((TextView) v.findViewById(R.id.tvIdStatus))
                    .setText(b.getString(KEY_ID_STATUS));
        }

        return v;
    }
}
