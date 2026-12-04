<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Thiết bị điện tử &amp; Linh kiện công nghệ</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="home" />
</jsp:include>

<main id="main-content" class="client-main client-main-home" tabindex="-1">
    <!-- Hero Dark Navy toàn chiều rộng có chiều sâu radial-gradient -->
    <section class="hero-section" aria-labelledby="heroHeading">
        <div class="container">
            <div class="hero-banner">
                <div>
                    <span class="hero-eyebrow">CoreTech Storefront</span>
                    <h1 id="heroHeading" class="hero-title">Thiết bị điện tử &amp; linh kiện công nghệ chuẩn hiệu năng</h1>
                    <p class="hero-desc">
                        Tìm nhanh điện thoại, laptop gaming, laptop văn phòng, CPU, RAM, ổ cứng SSD và phụ kiện chính hãng theo tên hoặc thông số kỹ thuật.
                    </p>

                    <form class="hero-search-form" method="get" action="${pageContext.request.contextPath}/products" role="search">
                        <label for="heroKeyword" class="sr-only">Tìm sản phẩm theo tên hoặc thông số kỹ thuật</label>
                        <input type="search"
                               id="heroKeyword"
                               name="keyword"
                               class="hero-search-input"
                               maxlength="100"
                               placeholder="Nhập tên sản phẩm hoặc thông số (VD: RTX, RAM 16GB, SSD, Core i5)...">
                        <button type="submit" class="btn btn-lg btn-primary">Tìm kiếm</button>
                    </form>

                    <div class="quick-tags" aria-label="Gợi ý tìm kiếm nhanh">
                        <span>Tìm nhanh:</span>
                        <c:url var="tagIphone" value="/products"><c:param name="keyword" value="iPhone" /></c:url>
                        <a href="<c:out value='${tagIphone}' />" class="quick-tag">iPhone</a>
                        <c:url var="tagRtx" value="/products"><c:param name="keyword" value="RTX" /></c:url>
                        <a href="<c:out value='${tagRtx}' />" class="quick-tag">RTX</a>
                        <c:url var="tagCoreI5" value="/products"><c:param name="keyword" value="Core i5" /></c:url>
                        <a href="<c:out value='${tagCoreI5}' />" class="quick-tag">Core i5</a>
                        <c:url var="tagRam" value="/products"><c:param name="keyword" value="RAM" /></c:url>
                        <a href="<c:out value='${tagRam}' />" class="quick-tag">RAM</a>
                        <c:url var="tagSsd" value="/products"><c:param name="keyword" value="SSD" /></c:url>
                        <a href="<c:out value='${tagSsd}' />" class="quick-tag">SSD</a>
                    </div>
                </div>

                <div class="hero-highlights" aria-label="Cam kết dịch vụ CoreTech">
                    <div class="highlight-item">
                        <span class="highlight-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>
                            </svg>
                        </span>
                        <div>
                            <h2 class="highlight-title">Chính hãng &amp; Bảo hành rõ ràng</h2>
                            <p class="highlight-text">Sản phẩm minh bạch cấu hình, hỗ trợ kỹ thuật và bảo hành theo tiêu chuẩn hãng.</p>
                        </div>
                    </div>
                    <div class="highlight-item">
                        <span class="highlight-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <rect x="4" y="4" width="16" height="16" rx="2"></rect>
                                <rect x="9" y="9" width="6" height="6"></rect>
                                <line x1="9" y1="1" x2="9" y2="4"></line>
                                <line x1="15" y1="1" x2="15" y2="4"></line>
                                <line x1="9" y1="20" x2="9" y2="23"></line>
                                <line x1="15" y1="20" x2="15" y2="23"></line>
                            </svg>
                        </span>
                        <div>
                            <h2 class="highlight-title">Tìm theo cấu hình thực tế</h2>
                            <p class="highlight-text">Tra cứu trực tiếp theo dòng chip, card đồ họa RTX, dung lượng RAM hoặc SSD.</p>
                        </div>
                    </div>
                    <div class="highlight-item">
                        <span class="highlight-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <polyline points="20 6 9 17 4 12"></polyline>
                            </svg>
                        </span>
                        <div>
                            <h2 class="highlight-title">Cập nhật tồn kho minh bạch</h2>
                            <p class="highlight-text">Hiển thị rõ tình trạng còn hàng hoặc tạm hết hàng trước khi đặt mua.</p>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <div class="container">
        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <circle cx="12" cy="12" r="10"></circle>
                    <line x1="12" y1="8" x2="12" y2="12"></line>
                    <line x1="12" y1="16" x2="12.01" y2="16"></line>
                </svg>
                <span><c:out value="${error}" /></span>
            </div>
        </c:if>

        <!-- Danh mục nổi bật: bố cục flex căn giữa cân đối + icon SVG riêng theo từng nhóm -->
        <section class="section-block" aria-labelledby="featuredCategoriesHeading">
            <div class="section-header">
                <div>
                    <h2 id="featuredCategoriesHeading" class="section-title">Danh mục nổi bật</h2>
                    <p class="section-subtitle">Chọn nhóm sản phẩm để xem đầy đủ các dòng máy và linh kiện trực thuộc.</p>
                </div>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-sm btn-secondary">
                    Xem tất cả sản phẩm
                </a>
            </div>

            <c:choose>
                <c:when test="${empty rootCategories}">
                    <div class="empty-card">
                        <p>Hiện chưa có danh mục nào để hiển thị.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="category-flex-grid">
                        <c:forEach var="cat" items="${rootCategories}">
                            <c:set var="catLower" value="${fn:toLowerCase(cat.categoryName)}" />
                            <c:url var="catUrl" value="/products">
                                <c:param name="categoryId" value="${cat.categoryId}" />
                            </c:url>
                            <a href="<c:out value='${catUrl}' />" class="category-card">
                                <span class="category-card-icon" aria-hidden="true">
                                    <c:choose>
                                        <c:when test="${fn:contains(catLower, 'điện thoại') or fn:contains(catLower, 'phone')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <rect x="6" y="2" width="12" height="20" rx="2"></rect>
                                                <line x1="12" y1="18" x2="12.01" y2="18"></line>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'laptop')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <rect x="3" y="4" width="18" height="12" rx="2"></rect>
                                                <line x1="2" y1="20" x2="22" y2="20"></line>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'linh kiện') or fn:contains(catLower, 'cpu') or fn:contains(catLower, 'ram') or fn:contains(catLower, 'ssd') or fn:contains(catLower, 'chip')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <rect x="5" y="5" width="14" height="14" rx="2"></rect>
                                                <rect x="9" y="9" width="6" height="6"></rect>
                                                <line x1="9" y1="1" x2="9" y2="5"></line>
                                                <line x1="15" y1="1" x2="15" y2="5"></line>
                                                <line x1="9" y1="19" x2="9" y2="23"></line>
                                                <line x1="15" y1="19" x2="15" y2="23"></line>
                                                <line x1="1" y1="9" x2="5" y2="9"></line>
                                                <line x1="1" y1="15" x2="5" y2="15"></line>
                                                <line x1="19" y1="9" x2="23" y2="9"></line>
                                                <line x1="19" y1="15" x2="23" y2="15"></line>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'chuột') or fn:contains(catLower, 'mouse')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <rect x="6" y="3" width="12" height="18" rx="6"></rect>
                                                <line x1="12" y1="7" x2="12" y2="11"></line>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'bàn phím') or fn:contains(catLower, 'keyboard')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <rect x="2" y="6" width="20" height="12" rx="2"></rect>
                                                <line x1="6" y1="10" x2="6.01" y2="10"></line>
                                                <line x1="10" y1="10" x2="10.01" y2="10"></line>
                                                <line x1="14" y1="10" x2="14.01" y2="10"></line>
                                                <line x1="18" y1="10" x2="18.01" y2="10"></line>
                                                <line x1="7" y1="14" x2="17" y2="14"></line>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'camera')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"></path>
                                                <circle cx="12" cy="13" r="4"></circle>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'đồng hồ') or fn:contains(catLower, 'watch')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <circle cx="12" cy="12" r="6"></circle>
                                                <polyline points="12 9 12 12 14 13"></polyline>
                                                <path d="M9 2h6l1 4H8l1-4z"></path>
                                                <path d="M8 18h8l-1 4H9l-1-4z"></path>
                                            </svg>
                                        </c:when>
                                        <c:when test="${fn:contains(catLower, 'tai nghe') or fn:contains(catLower, 'phụ kiện')}">
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <path d="M3 18v-6a9 9 0 0 1 18 0v6"></path>
                                                <path d="M21 19a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3z"></path>
                                                <path d="M3 19a2 2 0 0 0 2 2h1a2 2 0 0 0 2-2v-3a2 2 0 0 0-2-2H3z"></path>
                                            </svg>
                                        </c:when>
                                        <c:otherwise>
                                            <svg class="ui-icon" viewBox="0 0 24 24">
                                                <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                                <polyline points="12 12 20 7.5"></polyline>
                                                <polyline points="12 12 12 21"></polyline>
                                                <polyline points="12 12 4 7.5"></polyline>
                                            </svg>
                                        </c:otherwise>
                                    </c:choose>
                                </span>
                                <span class="category-card-content">
                                    <span class="category-card-name"><c:out value="${cat.categoryName}" /></span>
                                    <span class="category-card-cta">Khám phá →</span>
                                </span>
                            </a>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>

        <!-- Sản phẩm nổi bật trên nền sáng -->
        <section class="section-block" aria-labelledby="featuredProductsHeading">
            <div class="section-header">
                <div>
                    <h2 id="featuredProductsHeading" class="section-title">Sản phẩm nổi bật</h2>
                    <p class="section-subtitle">Các thiết bị và linh kiện đang mở bán mới nhất tại CoreTech.</p>
                </div>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">
                    Xem tất cả sản phẩm
                </a>
            </div>

            <c:choose>
                <c:when test="${empty featuredProducts}">
                    <div class="empty-card">
                        <h3>Chưa có sản phẩm nào đang mở bán</h3>
                        <p>Vui lòng quay lại sau hoặc liên hệ cửa hàng CoreTech.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="product-grid">
                        <c:forEach var="p" items="${featuredProducts}">
                            <c:set var="pCatLower" value="${fn:toLowerCase(p.categoryName)}" />
                            <c:url var="detailUrl" value="/product-detail">
                                <c:param name="id" value="${p.productId}" />
                            </c:url>
                            <article class="product-card">
                                <div class="product-card-visual">
                                    <div class="product-card-badges">
                                        <span class="badge badge-category">
                                            <c:out value="${p.categoryName}" />
                                        </span>
                                        <c:choose>
                                            <c:when test="${p.stockQuantity > 0}">
                                                <span class="badge badge-in-stock">Còn hàng</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge badge-out-of-stock">Hết hàng</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                    <span class="product-visual-badge" aria-hidden="true">
                                        <c:choose>
                                            <c:when test="${fn:contains(pCatLower, 'điện thoại') or fn:contains(pCatLower, 'phone')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="2" width="12" height="20" rx="2"></rect><line x1="12" y1="18" x2="12.01" y2="18"></line></svg>
                                            </c:when>
                                            <c:when test="${fn:contains(pCatLower, 'laptop')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="12" rx="2"></rect><line x1="2" y1="20" x2="22" y2="20"></line></svg>
                                            </c:when>
                                            <c:when test="${fn:contains(pCatLower, 'chuột') or fn:contains(pCatLower, 'mouse')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="3" width="12" height="18" rx="6"></rect><line x1="12" y1="7" x2="12" y2="11"></line></svg>
                                            </c:when>
                                            <c:when test="${fn:contains(pCatLower, 'bàn phím') or fn:contains(pCatLower, 'keyboard')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><rect x="2" y="6" width="20" height="12" rx="2"></rect><line x1="6" y1="10" x2="6.01" y2="10"></line><line x1="10" y1="10" x2="10.01" y2="10"></line><line x1="14" y1="10" x2="14.01" y2="10"></line><line x1="18" y1="10" x2="18.01" y2="10"></line><line x1="7" y1="14" x2="17" y2="14"></line></svg>
                                            </c:when>
                                            <c:when test="${fn:contains(pCatLower, 'camera')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"></path><circle cx="12" cy="13" r="4"></circle></svg>
                                            </c:when>
                                            <c:when test="${fn:contains(pCatLower, 'đồng hồ') or fn:contains(pCatLower, 'watch')}">
                                                <svg class="ui-icon" viewBox="0 0 24 24"><circle cx="12" cy="12" r="6"></circle><polyline points="12 9 12 12 14 13"></polyline></svg>
                                            </c:when>
                                            <c:otherwise>
                                                <svg class="ui-icon" viewBox="0 0 24 24"><rect x="5" y="5" width="14" height="14" rx="2"></rect><rect x="9" y="9" width="6" height="6"></rect><line x1="9" y1="1" x2="9" y2="5"></line><line x1="15" y1="1" x2="15" y2="5"></line><line x1="9" y1="19" x2="9" y2="23"></line><line x1="15" y1="19" x2="15" y2="23"></line></svg>
                                            </c:otherwise>
                                        </c:choose>
                                    </span>
                                </div>
                                <div class="product-card-body">
                                    <h3 class="product-card-title">
                                        <a href="<c:out value='${detailUrl}' />">
                                            <c:out value="${p.productName}" />
                                        </a>
                                    </h3>
                                    <div class="product-specs-box">
                                        <p class="product-card-specs">
                                            <c:choose>
                                                <c:when test="${not empty p.specs}">
                                                    <c:out value="${p.specs}" />
                                                </c:when>
                                                <c:otherwise>Thiết bị công nghệ chính hãng CoreTech.</c:otherwise>
                                            </c:choose>
                                        </p>
                                    </div>
                                    <div class="product-card-footer">
                                        <div class="product-price">
                                            <fmt:formatNumber value="${p.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </div>
                                        <a href="<c:out value='${detailUrl}' />"
                                           class="btn btn-sm btn-outline-accent btn-full"
                                           aria-label="Xem chi tiết <c:out value='${p.productName}' />">
                                            Xem chi tiết
                                        </a>
                                    </div>
                                </div>
                            </article>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
