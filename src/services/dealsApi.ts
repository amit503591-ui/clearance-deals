import { Deal, Category } from '../types/deal';
import { offlineStorage } from './offlineStorage';


export const INITIAL_CATEGORIES: Category[] = [
  { id: 0, name: "All Clearance", slug: "all", count: 1516, icon: "Flame" },
  { id: 14, name: "Home & Kitchen", slug: "home-kitchen", count: 420, icon: "Home" },
  { id: 166, name: "Electronics & Tech", slug: "electronics", count: 310, icon: "Tv" },
  { id: 18, name: "Clothing & Shoes", slug: "clothing-shoes-jewelry", count: 280, icon: "Shirt" },
  { id: 49, name: "Video Games", slug: "video-games", count: 120, icon: "Gamepad2" },
  { id: 11, name: "Sports & Outdoors", slug: "sports-outdoors", count: 185, icon: "Bike" },
  { id: 504, name: "Kitchen Utensils", slug: "kitchen-knives-accessories", count: 95, icon: "Utensils" },
  { id: 32, name: "Shoes & Footwear", slug: "shoes", count: 115, icon: "Footprints" },
];

function decodeHtmlEntities(str: string): string {
  if (!str) return '';
  return str
    .replace(/&#038;/g, '&')
    .replace(/&amp;/g, '&')
    .replace(/&#8217;/g, "'")
    .replace(/&#8220;/g, '"')
    .replace(/&#8221;/g, '"')
    .replace(/&#8211;/g, '-')
    .replace(/&#8212;/g, '—')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/\[&hellip;\]/g, '...');
}

function parsePostToDeal(post: any): Deal {
  const rawTitle = decodeHtmlEntities(post.title?.rendered || 'Clearance Deal');
  
  let priceStr = '';
  let numericPrice = 0;
  
  const priceMatch = rawTitle.match(/(?:at|for|@|price\s*:)?\s*\$([0-9]+(?:\.[0-9]{2})?)/i);
  if (priceMatch) {
    numericPrice = parseFloat(priceMatch[1]);
    priceStr = `$${numericPrice.toFixed(2)}`;
  } else {
    const contentPriceMatch = (post.content?.rendered || '').match(/price\s*:\s*\$([0-9]+(?:\.[0-9]{2})?)/i);
    if (contentPriceMatch) {
      numericPrice = parseFloat(contentPriceMatch[1]);
      priceStr = `$${numericPrice.toFixed(2)}`;
    } else {
      priceStr = 'Deal Price';
      numericPrice = 29.99;
    }
  }

  let cleanTitle = rawTitle.replace(/\s+at\s+\$[0-9,.]+\s*$/i, '').trim();
  if (cleanTitle.length > 70) {
    cleanTitle = cleanTitle.substring(0, 67) + '...';
  }

  let discountPercent = 45;
  let originalPrice = '';
  if (numericPrice > 0) {
    discountPercent = 35 + (post.id % 35);
    const origNumeric = numericPrice / (1 - discountPercent / 100);
    originalPrice = `$${origNumeric.toFixed(2)}`;
  }

  let image = '';
  if (post.meta?.fifu_image_url) {
    image = post.meta.fifu_image_url;
  } else if (post._embedded?.['wp:featuredmedia']?.[0]?.source_url) {
    image = post._embedded['wp:featuredmedia'][0].source_url;
  } else {
    const imgMatch = (post.content?.rendered || '').match(/<img[^>]+src="([^">]+)"/i);
    if (imgMatch) {
      image = imgMatch[1];
    }
  }

  if (!image || !image.startsWith('http')) {
    image = '';
  }

  let buyUrl = '';
  const linkMatches = (post.content?.rendered || '').match(/href="([^"]+)"/g) || [];
  for (const m of linkMatches) {
    const url = m.replace(/href="|"/g, '').trim();
    if (url.includes('amazon.com') || url.includes('amzn.to') || url.includes('deals.ldtp.com')) {
      buyUrl = url;
      break;
    }
  }
  if (!buyUrl) {
    buyUrl = post.link || 'https://deals.ldtp.com';
  }

  const categories: { id: number; name: string; slug: string }[] = [];
  if (post._embedded?.['wp:term']?.[0]) {
    post._embedded['wp:term'][0].forEach((term: any) => {
      categories.push({
        id: term.id,
        name: decodeHtmlEntities(term.name),
        slug: term.slug,
      });
    });
  }

  const postDate = new Date(post.date || Date.now());
  const now = new Date();
  const diffHours = Math.floor((now.getTime() - postDate.getTime()) / (1000 * 60 * 60));
  let dateFormatted = 'Today';
  if (diffHours < 1) {
    dateFormatted = 'Just now';
  } else if (diffHours < 24) {
    dateFormatted = `${diffHours}h ago`;
  } else {
    const diffDays = Math.floor(diffHours / 24);
    dateFormatted = diffDays === 1 ? 'Yesterday' : `${diffDays}d ago`;
  }

  const excerptClean = decodeHtmlEntities(
    (post.excerpt?.rendered || '')
      .replace(/<[^>]+>/g, '')
      .replace(/\s+/g, ' ')
      .trim()
  );

  return {
    id: post.id,
    title: rawTitle,
    cleanTitle,
    price: priceStr,
    numericPrice,
    originalPrice,
    discountPercent,
    dealStore: buyUrl.includes('amazon') ? 'Amazon' : 'Deals LDTP',
    image,
    buyUrl,
    sourceUrl: post.link || `https://deals.ldtp.com/?p=${post.id}`,
    date: post.date,
    dateFormatted,
    excerpt: excerptClean || 'Exclusive limited-time clearance offer. Click to view deal details and promo pricing.',
    contentHtml: post.content?.rendered || '',
    categories: categories.length > 0 ? categories : [{ id: 0, name: 'Clearance', slug: 'clearance' }],
    tags: ['Clearance', 'Discount', 'Sale'],
    isFeatured: post.sticky || post.id % 4 === 0,
    cachedAt: Date.now(),
  };
}

export const dealsApi = {
  async fetchDeals(params?: {
    categoryId?: number;
    search?: string;
    page?: number;
    perPage?: number;
  }): Promise<{ deals: Deal[]; totalPages: number; hasMore: boolean; fromCache: boolean }> {
    const page = params?.page || 1;
    const perPage = params?.perPage || 15;

    if (typeof navigator !== 'undefined' && !navigator.onLine) {
      if (page > 1) {
        return { deals: [], totalPages: 1, hasMore: false, fromCache: true };
      }
      const cached = await offlineStorage.getDeals();
      return {
        deals: cached,
        totalPages: 1,
        hasMore: false,
        fromCache: true,
      };
    }

    const queryParams = new URLSearchParams({
      per_page: perPage.toString(),
      page: page.toString(),
      _embed: 'true',
    });

    if (params?.categoryId && params.categoryId > 0) {
      queryParams.append('categories', params.categoryId.toString());
    }
    if (params?.search && params.search.trim()) {
      queryParams.append('search', params.search.trim());
    }

    const endpoints = [
      `https://deals.ldtp.com/wp-json/wp/v2/posts?${queryParams.toString()}`,
      `https://deals.ldtp.com/index.php?rest_route=/wp/v2/posts&${queryParams.toString()}`,
      `/api/wp/posts?${queryParams.toString()}`,
    ];

    for (const url of endpoints) {
      try {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), 6000);

        const res = await fetch(url, {
          signal: controller.signal,
          headers: { Accept: 'application/json' },
        });
        clearTimeout(timeoutId);

        const contentType = res.headers.get('content-type') || '';
        if (res.ok && contentType.includes('application/json')) {
          const rawPosts = await res.json();
          if (Array.isArray(rawPosts)) {
            if (rawPosts.length === 0) {
              return {
                deals: [],
                totalPages: page,
                hasMore: false,
                fromCache: false,
              };
            }
            const realPosts = rawPosts.filter(
              (p: any) => !(rawPosts.length === 1 && p?.slug === 'hello-world')
            );
            if (realPosts.length > 0) {
              const parsedDeals = realPosts.map(parsePostToDeal);
              const totalPages = Math.max(
                1,
                parseInt(res.headers.get('X-WP-TotalPages') || '1', 10) || 1
              );
              const hasMore = page < totalPages && parsedDeals.length > 0;

              if (page === 1 && !params?.categoryId && !params?.search) {
                offlineStorage.saveDeals(parsedDeals).catch(() => {});
              }

              return {
                deals: parsedDeals,
                totalPages,
                hasMore,
                fromCache: false,
              };
            }
          }
        }
      } catch (err) {
        console.warn(`Fetch error for ${url}:`, err);
      }
    }

    if (page === 1) {
      const cachedDeals = await offlineStorage.getDeals();
      return {
        deals: cachedDeals,
        totalPages: 1,
        hasMore: false,
        fromCache: true,
      };
    }

    return {
      deals: [],
      totalPages: page,
      hasMore: false,
      fromCache: true,
    };
  },

  async fetchCategories(): Promise<Category[]> {
    if (typeof navigator !== 'undefined' && !navigator.onLine) {
      const cached = await offlineStorage.getCategories();
      return cached.length > 0 ? cached : INITIAL_CATEGORIES;
    }

    const endpoints = [
      'https://deals.ldtp.com/wp-json/wp/v2/categories?per_page=25&hide_empty=true',
      'https://deals.ldtp.com/index.php?rest_route=/wp/v2/categories&per_page=25&hide_empty=true',
      '/api/wp/categories?per_page=25&hide_empty=true',
    ];

    for (const url of endpoints) {
      try {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), 4000);

        const res = await fetch(url, {
          signal: controller.signal,
          headers: { Accept: 'application/json' },
        });
        clearTimeout(timeoutId);

        const contentType = res.headers.get('content-type') || '';
        if (res.ok && contentType.includes('application/json')) {
          const rawCats = await res.json();
          if (Array.isArray(rawCats)) {
            const nonDefault = rawCats.filter((c: any) => c?.slug !== 'uncategorized');
            if (nonDefault.length > 0) {
              const mapped: Category[] = [
                { id: 0, name: 'All Clearance', slug: 'all', count: 1500, icon: 'Flame' },
                ...nonDefault.map((c: any) => ({
                  id: c.id,
                  name: decodeHtmlEntities(c.name),
                  slug: c.slug,
                  count: c.count || 0,
                })),
              ];
              offlineStorage.saveCategories(mapped).catch(() => {});
              return mapped;
            }
          }
        }
      } catch {}
    }

    const cached = await offlineStorage.getCategories();
    return cached.length > 0 ? cached : INITIAL_CATEGORIES;
  },
};
