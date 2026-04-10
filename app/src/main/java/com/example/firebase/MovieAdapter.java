package com.example.firebase;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firebase.models.Movie;

import java.util.List;

public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    private Context context;
    private List<Movie> movieList;
    private OnBookClickListener onBookClickListener;

    public interface OnBookClickListener {
        void onBookClick(Movie movie);
    }

    public MovieAdapter(Context context, List<Movie> movieList, OnBookClickListener onBookClickListener) {
        this.context = context;
        this.movieList = movieList;
        this.onBookClickListener = onBookClickListener;
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        Movie movie = movieList.get(position);
        holder.tvMovieTitle.setText(movie.getTitle());
        holder.tvMovieGenre.setText(movie.getGenre());
        holder.tvMovieDescription.setText(movie.getDescription());
        
        // Handle images from drawable based on image name or default
        if ("img".equals(movie.getImageUrl())) {
            holder.ivMoviePoster.setImageResource(R.drawable.img);
        } else if ("img_1".equals(movie.getImageUrl())) {
            holder.ivMoviePoster.setImageResource(R.drawable.img_1);
        } else {
            holder.ivMoviePoster.setImageResource(R.drawable.ic_launcher_background);
        }
        
        holder.btnBook.setOnClickListener(v -> {
            if (onBookClickListener != null) {
                onBookClickListener.onBookClick(movie);
            }
        });
    }

    @Override
    public int getItemCount() {
        return movieList.size();
    }

    public static class MovieViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMoviePoster;
        TextView tvMovieTitle, tvMovieGenre, tvMovieDescription;
        Button btnBook;

        public MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            ivMoviePoster = itemView.findViewById(R.id.ivMoviePoster);
            tvMovieTitle = itemView.findViewById(R.id.tvMovieTitle);
            tvMovieGenre = itemView.findViewById(R.id.tvMovieGenre);
            tvMovieDescription = itemView.findViewById(R.id.tvMovieDescription);
            btnBook = itemView.findViewById(R.id.btnBook);
        }
    }
}