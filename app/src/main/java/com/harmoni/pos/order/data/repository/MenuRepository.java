package com.harmoni.pos.order.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.harmoni.pos.order.PosApplication;
import com.harmoni.pos.order.data.model.ApiResponse;
import com.harmoni.pos.order.data.model.Category;
import com.harmoni.pos.order.data.model.Product;
import com.harmoni.pos.order.data.model.ProductPageResponse;
import com.harmoni.pos.order.data.remote.ApiClient;
import com.harmoni.pos.order.util.JsonCache;
import com.harmoni.pos.order.util.Pagination;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MenuRepository {

    public interface RepositoryCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static Handler mainHandler;

    /** Created lazily so the class can be referenced without an Android main Looper (unit tests). */
    private static Handler main() {
        Handler handler = mainHandler;
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
            mainHandler = handler;
        }
        return handler;
    }

    private static final Map<Integer, List<Product>> memoryProducts = new HashMap<>();
    private static final Map<Integer, ProductPageResponse> memoryProductPages = new ConcurrentHashMap<>();
    private static final Object CATEGORY_LOCK = new Object();
    private static final List<RepositoryCallback<List<Category>>> pendingCategoryCallbacks = new ArrayList<>();
    private static boolean categoriesLoading;
    private static List<Category> memoryCategories;

    private static final String MENU_PREFS = "menu_cache_prefs";
    private static final String KEY_OWNER = "owner";

    /**
     * Categories are tier-scoped, so the disk cache is only valid for the user that
     * populated it. Keep it across logins for the same user; invalidate it when a
     * different user signs in.
     */
    public static void onAuthenticated(String username) {
        if (username == null) return;
        Context context;
        try {
            context = PosApplication.getAppContext();
        } catch (IllegalStateException e) {
            // Application not initialised (e.g. unit tests): nothing cached to validate.
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(MENU_PREFS, Context.MODE_PRIVATE);
        String owner = prefs.getString(KEY_OWNER, null);
        if (!username.equals(owner)) {
            if (owner != null) clearCache();
            prefs.edit().putString(KEY_OWNER, username).apply();
        }
    }

    /** Categories already resolved in this process, or null when not loaded yet. */
    public static List<Category> getCachedCategories() {
        return memoryCategories;
    }

    /** Starts a category load without a consumer, so the order tabs open instantly. */
    public static void prefetchCategories() {
        new MenuRepository().getCategories(new RepositoryCallback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> data) {
                if (data != null && !data.isEmpty()) {
                    prefetchFirstProducts(data.get(0).getId());
                }
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private static void prefetchFirstProducts(int categoryId) {
        new MenuRepository().getProductsPage(
                categoryId, null, Pagination.PAGE_SIZE,
                new RepositoryCallback<ProductPageResponse>() {
                    @Override
                    public void onSuccess(ProductPageResponse data) {
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    public void getCategories(RepositoryCallback<List<Category>> callback) {
        List<Category> cached = memoryCategories;
        if (cached != null) {
            main().post(() -> callback.onSuccess(cached));
            return;
        }
        synchronized (CATEGORY_LOCK) {
            pendingCategoryCallbacks.add(callback);
            if (categoriesLoading) return;
            categoriesLoading = true;
        }
        EXECUTOR.execute(() -> {
            List<Category> disk = JsonCache.readCategories(PosApplication.getAppContext());
            if (disk != null) {
                memoryCategories = disk;
                finishCategories(true, disk, null);
                return;
            }
            ApiClient.menuService().categories().enqueue(new Callback<ApiResponse<List<Category>>>() {
                @Override
                public void onResponse(Call<ApiResponse<List<Category>>> call, Response<ApiResponse<List<Category>>> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                        List<Category> data = response.body().getData();
                        memoryCategories = data;
                        EXECUTOR.execute(() -> JsonCache.writeCategories(PosApplication.getAppContext(), data));
                        finishCategories(true, data, null);
                    } else {
                        finishCategories(false, null, errorMessage(response));
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<List<Category>>> call, Throwable t) {
                    finishCategories(false, null, t.getMessage());
                }
            });
        });
    }

    private static void finishCategories(boolean success, List<Category> data, String error) {
        List<RepositoryCallback<List<Category>>> callbacks;
        synchronized (CATEGORY_LOCK) {
            categoriesLoading = false;
            callbacks = new ArrayList<>(pendingCategoryCallbacks);
            pendingCategoryCallbacks.clear();
        }
        main().post(() -> {
            for (RepositoryCallback<List<Category>> callback : callbacks) {
                if (success) {
                    callback.onSuccess(data);
                } else {
                    callback.onError(error);
                }
            }
        });
    }

    public void getProducts(int categoryId, RepositoryCallback<List<Product>> callback) {
        List<Product> memory = memoryProducts.get(categoryId);
        if (memory != null) {
            main().post(() -> callback.onSuccess(memory));
            return;
        }
        EXECUTOR.execute(() -> {
            List<Product> cached = JsonCache.readProducts(PosApplication.getAppContext(), categoryId);
            if (cached != null) {
                memoryProducts.put(categoryId, cached);
                main().post(() -> callback.onSuccess(cached));
            }
            fetchProducts(categoryId, callback, cached != null);
        });
    }

    private void fetchProducts(int categoryId, RepositoryCallback<List<Product>> callback, boolean silent) {
        ApiClient.menuService().productsByCategory(categoryId).enqueue(new Callback<ApiResponse<List<Product>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Product>>> call, Response<ApiResponse<List<Product>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    List<Product> data = response.body().getData();
                    EXECUTOR.execute(() -> {
                        JsonCache.writeProducts(PosApplication.getAppContext(), categoryId, data);
                        memoryProducts.put(categoryId, data);
                    });
                    callback.onSuccess(data);
                } else if (!silent) {
                    callback.onError(errorMessage(response));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Product>>> call, Throwable t) {
                if (!silent) {
                    callback.onError(t.getMessage());
                }
            }
        });
    }

    /**
     * One cursor page of products for a category. Pages are not cached individually;
     * the first page is written to the disk cache so a cold start still has content.
     */
    public void getProductsPage(int categoryId, Integer beforeId, int limit,
                                RepositoryCallback<com.harmoni.pos.order.data.model.ProductPageResponse> callback) {
        final boolean firstPage = beforeId == null;
        if (firstPage) {
            ProductPageResponse cached = memoryProductPages.get(categoryId);
            if (cached != null) {
                main().post(() -> callback.onSuccess(cached));
                return;
            }
        }
        ApiClient.menuService().productsByCategoryPage(categoryId, limit, beforeId)
                .enqueue(new Callback<ApiResponse<com.harmoni.pos.order.data.model.ProductPageResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<com.harmoni.pos.order.data.model.ProductPageResponse>> call,
                                           Response<ApiResponse<com.harmoni.pos.order.data.model.ProductPageResponse>> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            com.harmoni.pos.order.data.model.ProductPageResponse page = response.body().getData();
                            if (firstPage) {
                                memoryProductPages.put(categoryId, page);
                                List<com.harmoni.pos.order.data.model.Product> products = page.getProducts();
                                EXECUTOR.execute(() -> JsonCache.writeProducts(
                                        PosApplication.getAppContext(), categoryId, products));
                            }
                            callback.onSuccess(page);
                        } else {
                            callback.onError(errorMessage(response));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<com.harmoni.pos.order.data.model.ProductPageResponse>> call,
                                          Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    public static void clearCache() {
        memoryCategories = null;
        memoryProducts.clear();
        memoryProductPages.clear();
        synchronized (CATEGORY_LOCK) {
            pendingCategoryCallbacks.clear();
            categoriesLoading = false;
        }
        EXECUTOR.execute(() -> JsonCache.clear(PosApplication.getAppContext()));
    }

    private static <T> String errorMessage(Response<ApiResponse<T>> response) {
        if (response.code() == 401) return "Session expired – please login again";
        if (response.code() == 403) return "Access denied – you don't have permission (403)";
        return "HTTP " + response.code();
    }
}
