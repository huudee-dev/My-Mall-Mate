package com.example.mymallmate;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Builds the small offer card used on the homepage ("Special Offers") and on the mall page
 * ("Offers in This Mall"). Tapping the card or "View Offer" opens the existing
 * StoreDetailsActivity of the offer's store - no new screen is involved.
 */
public final class OfferCardFactory {

    private OfferCardFactory() {
    }

    public static View create(Context context, ViewGroup parent, Offer offer) {

        View card = LayoutInflater.from(context)
                .inflate(R.layout.item_offer_card, parent, false);

        ImageView img = card.findViewById(R.id.imgOfferStore);
        TextView tvBadge = card.findViewById(R.id.tvOfferDiscount);
        TextView tvStore = card.findViewById(R.id.tvOfferStoreName);
        TextView tvTitle = card.findViewById(R.id.tvOfferTitle);
        TextView tvMall = card.findViewById(R.id.tvOfferMall);
        View btnView = card.findViewById(R.id.btnViewOffer);

        img.setImageResource(AppUtils.getStoreBannerRes(offer.storeName, offer.mallName));
        img.setContentDescription(offer.storeName);
        tvBadge.setText(offer.discountLabel(context));

        // "Ends in 3 days" badge: only for offers ending within 14 days; red when it ends today/tomorrow.
        TextView tvEnds = card.findViewById(R.id.tvOfferEnds);
        String ends = offer.endsLabel(context);
        if (tvEnds != null) {
            if (ends == null) {
                tvEnds.setVisibility(View.GONE);
            } else {
                tvEnds.setText(ends);
                tvEnds.setBackgroundResource(offer.daysLeft() <= 1
                        ? R.drawable.bg_discount_badge : R.drawable.bg_ends_badge);
                tvEnds.setVisibility(View.VISIBLE);
            }
        }
        tvStore.setText(offer.storeName);
        tvTitle.setText(Tr.t(context, offer.title));
        tvMall.setText(Tr.t(context, offer.mallName));

        View.OnClickListener open = v -> openStore(context, offer);
        card.setOnClickListener(open);
        btnView.setOnClickListener(open);

        return card;
    }

    /** Same extras that MallDetailsActivity sends, so StoreDetailsActivity behaves identically. */
    private static void openStore(Context context, Offer offer) {
        Intent intent = new Intent(context, StoreDetailsActivity.class);
        intent.putExtra("STORE_NAME", offer.storeName);
        intent.putExtra("STORE_CATEGORY", offer.category);
        intent.putExtra("STORE_IMAGE", AppUtils.getStoreLogoRes(offer.storeName));
        context.startActivity(intent);
    }
}