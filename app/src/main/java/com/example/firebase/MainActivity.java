package com.example.firebase;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firebase.models.Movie;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvMovies;
    private MovieAdapter adapter;
    private List<Movie> movieList;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        rvMovies = findViewById(R.id.rvMovies);
        movieList = new ArrayList<>();
        
        rvMovies.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MovieAdapter(this, movieList, movie -> {
            Intent intent = new Intent(MainActivity.this, BookingActivity.class);
            intent.putExtra("movieId", movie.getId());
            intent.putExtra("movieTitle", movie.getTitle());
            startActivity(intent);
        });
        rvMovies.setAdapter(adapter);

        loadMovies();
    }

    private void loadMovies() {
        db.collection("movies")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        movieList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Movie movie = document.toObject(Movie.class);
                            movie.setId(document.getId());
                            movieList.add(movie);
                        }
                        adapter.notifyDataSetChanged();
                        
                        if (movieList.isEmpty()) {
                            seedData();
                        }
                    } else {
                        Toast.makeText(MainActivity.this, "Error getting movies", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void seedData() {
        // Hoán đổi ảnh: Avengers dùng img_1, Lion King dùng img
        Movie movie1 = new Movie("1", "Avengers: Endgame", "The grave course of events set in motion by Thanos...", "img_1", "Action");
        Movie movie2 = new Movie("2", "The Lion King", "After the murder of his father, a young lion prince flees...", "img", "Adventure");
        
        db.collection("movies").document("1").set(movie1);
        db.collection("movies").document("2").set(movie2).addOnSuccessListener(aVoid -> loadMovies());
    }
}