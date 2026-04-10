package com.example.firebase;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.firebase.models.Showtime;
import com.example.firebase.models.Ticket;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookingActivity extends AppCompatActivity {

    private TextView tvMovieTitle;
    private EditText etSeatNumber;
    private Spinner spShowtimes;
    private Button btnConfirm;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String movieId;
    private String movieTitle;
    private List<Showtime> showtimeList;
    private List<String> showtimeDisplayList;
    private ArrayAdapter<String> spinnerAdapter;
    
    private static final int NOTIFICATION_PERMISSION_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvMovieTitle = findViewById(R.id.tvBookingMovieTitle);
        etSeatNumber = findViewById(R.id.etSeatNumber);
        spShowtimes = findViewById(R.id.spShowtimes);
        btnConfirm = findViewById(R.id.btnConfirmBooking);

        movieId = getIntent().getStringExtra("movieId");
        movieTitle = getIntent().getStringExtra("movieTitle");
        tvMovieTitle.setText("Booking for: " + movieTitle);

        showtimeList = new ArrayList<>();
        showtimeDisplayList = new ArrayList<>();
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, showtimeDisplayList);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spShowtimes.setAdapter(spinnerAdapter);

        loadShowtimes();

        btnConfirm.setOnClickListener(v -> checkPermissionAndBook());
    }

    private void checkPermissionAndBook() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_CODE);
            } else {
                confirmBooking();
            }
        } else {
            confirmBooking();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                confirmBooking();
            } else {
                Toast.makeText(this, "Bạn cần cho phép thông báo để nhận vé!", Toast.LENGTH_SHORT).show();
                // Vẫn cho đặt vé nhưng cảnh báo không có thông báo
                confirmBooking();
            }
        }
    }

    private void loadShowtimes() {
        db.collection("showtimes")
                .whereEqualTo("movieId", movieId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        showtimeList.clear();
                        showtimeDisplayList.clear();
                        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                        
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Showtime showtime = document.toObject(Showtime.class);
                            showtime.setId(document.getId());
                            showtimeList.add(showtime);
                            showtimeDisplayList.add(sdf.format(showtime.getTime()) + " - $" + showtime.getPrice());
                        }
                        
                        if (showtimeList.isEmpty()) {
                            seedShowtimes();
                        } else {
                            spinnerAdapter.notifyDataSetChanged();
                        }
                    }
                });
    }

    private void seedShowtimes() {
        long now = System.currentTimeMillis();
        Showtime s1 = new Showtime(null, movieId, "theater_1", new Date(now + 600000), 12.5); 
        Showtime s2 = new Showtime(null, movieId, "theater_1", new Date(now + 1200000), 10.0);
        
        db.collection("showtimes").add(s1);
        db.collection("showtimes").add(s2).addOnSuccessListener(documentReference -> loadShowtimes());
    }

    private void confirmBooking() {
        if (showtimeList.isEmpty()) {
            Toast.makeText(this, "No showtimes available", Toast.LENGTH_SHORT).show();
            return;
        }

        String seat = etSeatNumber.getText().toString().trim();
        if (TextUtils.isEmpty(seat)) {
            etSeatNumber.setError("Seat number required");
            return;
        }

        int selectedIndex = spShowtimes.getSelectedItemPosition();
        Showtime selectedShowtime = showtimeList.get(selectedIndex);

        String userId = mAuth.getCurrentUser().getUid();
        String ticketId = db.collection("tickets").document().getId();
        
        Ticket ticket = new Ticket(ticketId, userId, selectedShowtime.getId(), seat, new Date());

        db.collection("tickets").document(ticketId).set(ticket)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(BookingActivity.this, "Ticket Booked!", Toast.LENGTH_SHORT).show();
                    showImmediateNotification(selectedShowtime, seat);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(BookingActivity.this, "Booking Failed", Toast.LENGTH_SHORT).show();
                });
    }

    private void showImmediateNotification(Showtime showtime, String seat) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "booking_notifications";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Booking Notifications", NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        String timeStr = sdf.format(showtime.getTime());

        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Đặt vé thành công!")
                .setContentText("Phim: " + movieTitle + " | Ghế: " + seat)
                .setStyle(new NotificationCompat.BigTextStyle().bigText("Bạn đã đặt vé thành công cho phim: " + movieTitle + "\nGiờ chiếu: " + timeStr + "\nSố ghế: " + seat + "\nHãy đến đúng giờ nhé!"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL) // Rung và chuông
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        notificationManager.notify((int) System.currentTimeMillis(), builder.build());
    }
}