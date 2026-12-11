# BZEAD Product-Type Icon Worker

- Worker name: `bzead-product-icons`
- Public endpoint: `https://bzead-product-icons.noreply-soulmateapp.workers.dev`
- Private R2 binding: `ICONS_BUCKET` -> `icons-gallery-library`
- Current icon route: `GET /icons/{product-type}.webp`
- R2 object key: `bzeadicons1/{product-type}.webp`
- The Worker serves only WebP GET/HEAD requests and never exposes R2 listing, writes, deletes, or credentials.
- The legacy `/icons/{main-category}/{subcategory}/{product-type}.webp` route remains available for older assets.
- Successful images are marked immutable for one year. Android uses a version query parameter; increment it when replacing icon content.
