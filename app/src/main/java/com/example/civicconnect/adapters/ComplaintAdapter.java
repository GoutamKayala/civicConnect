package com.example.civicconnect.adapters;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.civicconnect.R;
import com.example.civicconnect.models.Complaint;
import java.util.List;

public class ComplaintAdapter extends RecyclerView.Adapter<ComplaintAdapter.ComplaintViewHolder> {

    private List<Complaint> complaintList;
    private OnComplaintClickListener listener;

    public interface OnComplaintClickListener {
        void onComplaintClick(Complaint complaint);
    }

    public ComplaintAdapter(List<Complaint> complaintList, OnComplaintClickListener listener) {
        this.complaintList = complaintList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ComplaintViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_complaint, parent, false);
        return new ComplaintViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ComplaintViewHolder holder, int position) {
        Complaint complaint = complaintList.get(position);
        holder.tvDescription.setText(complaint.getDescription());
        holder.tvAddress.setText(complaint.getAddress());
        holder.tvStatus.setText(complaint.getStatus());

        // Set background color based on status
        int statusColor = holder.itemView.getContext().getResources().getColor(R.color.orange);
        if ("Work in Progress".equals(complaint.getStatus())) {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.blue);
        } else if ("Completed".equals(complaint.getStatus())) {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.primaryColor);
        }
        holder.tvStatus.setBackgroundColor(statusColor);

        // Check if image is Base64 encoded or a URL
        String imageUrl = complaint.getImageUrl();
        if (imageUrl != null && imageUrl.startsWith("base64:")) {
            try {
                String pureBase64 = imageUrl.substring(7);
                byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                holder.ivComplaint.setImageBitmap(decodedByte);
            } catch (Exception e) {
                holder.ivComplaint.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(holder.ivComplaint);
        }

        holder.itemView.setOnClickListener(v -> listener.onComplaintClick(complaint));
    }

    @Override
    public int getItemCount() {
        return complaintList.size();
    }

    public static class ComplaintViewHolder extends RecyclerView.ViewHolder {
        ImageView ivComplaint;
        TextView tvDescription, tvAddress, tvStatus;

        public ComplaintViewHolder(@NonNull View itemView) {
            super(itemView);
            ivComplaint = itemView.findViewById(R.id.ivComplaint);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvAddress = itemView.findViewById(R.id.tvAddress);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}
