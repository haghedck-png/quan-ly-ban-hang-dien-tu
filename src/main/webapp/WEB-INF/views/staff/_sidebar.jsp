<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="staffRole" value="${sessionScope.currentUser.roleName}" />
<c:set var="activeStaffMenu" value="${not empty param.activeMenu ? param.activeMenu : requestScope.activeMenu}" />
<c:choose>
    <c:when test="${staffRole == 'ADMIN'}">
        <jsp:include page="../admin/_sidebar.jsp">
            <jsp:param name="activeMenu" value="${activeStaffMenu}" />
        </jsp:include>
    </c:when>
    <c:otherwise>
        <a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
        <aside class="admin-sidebar" aria-label="Điều hướng khu vực nhân viên CoreTech">
            <div class="sidebar-top">
                <a href="${pageContext.request.contextPath}/staff/dashboard" class="sidebar-brand">
                    <span class="brand-mark" aria-hidden="true">CT</span>
                    <span class="brand-text">
                        <span class="brand-name">CORETECH</span>
                        <span class="brand-sub">
                            <c:choose>
                                <c:when test="${staffRole == 'SALES'}">Khu vực bán hàng</c:when>
                                <c:when test="${staffRole == 'WAREHOUSE'}">Khu vực kho hàng</c:when>
                                <c:when test="${staffRole == 'TECHNICAL'}">Khu vực kỹ thuật</c:when>
                                <c:otherwise>Khu vực nhân viên</c:otherwise>
                            </c:choose>
                        </span>
                    </span>
                </a>
                <button type="button"
                        id="staffSidebarToggle"
                        class="sidebar-toggle"
                        aria-expanded="false"
                        aria-controls="staffSidebarContent"
                        aria-label="Mở hoặc đóng menu điều hướng">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <line x1="4" y1="6" x2="20" y2="6"></line>
                        <line x1="4" y1="12" x2="20" y2="12"></line>
                        <line x1="4" y1="18" x2="20" y2="18"></line>
                    </svg>
                </button>
            </div>

            <div id="staffSidebarContent" class="sidebar-collapsible">
                <div class="sidebar-user">
                    <div class="sidebar-user-name">
                        <c:out value="${sessionScope.currentUser.fullname}" />
                    </div>
                    <div class="sidebar-user-meta">
                        <span class="sidebar-user-role">
                            <c:out value="${staffRole}" />
                        </span>
                    </div>
                </div>

                <nav class="sidebar-nav" aria-label="Menu nghiệp vụ nhân viên">
                    <div class="nav-section-label">
                        <c:choose>
                            <c:when test="${staffRole == 'SALES'}">Nghiệp vụ bán hàng</c:when>
                            <c:when test="${staffRole == 'WAREHOUSE'}">Nghiệp vụ kho hàng</c:when>
                            <c:when test="${staffRole == 'TECHNICAL'}">Nghiệp vụ kỹ thuật</c:when>
                            <c:otherwise>Khu vực nhân viên</c:otherwise>
                        </c:choose>
                    </div>

                    <a href="${pageContext.request.contextPath}/staff/dashboard"
                       class="nav-item ${activeStaffMenu == 'staff_dashboard' ? 'active' : ''}"
                       <c:if test="${activeStaffMenu == 'staff_dashboard'}">aria-current="page"</c:if>>
                        <span class="nav-item-label">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <rect x="3" y="3" width="7" height="7" rx="1"></rect>
                                <rect x="14" y="3" width="7" height="7" rx="1"></rect>
                                <rect x="3" y="14" width="7" height="7" rx="1"></rect>
                                <rect x="14" y="14" width="7" height="7" rx="1"></rect>
                            </svg>
                            <span>Tổng quan nhân viên</span>
                        </span>
                    </a>

                    <c:if test="${staffRole == 'SALES'}">
                        <c:url var="salesReconcileUrl" value="/staff/sales/orders">
                            <c:param name="paymentMethod" value="BANK_TRANSFER" />
                            <c:param name="paymentStatus" value="UNPAID" />
                        </c:url>
                        <c:url var="salesCatalogUrl" value="/staff/catalog">
                            <c:param name="tab" value="products" />
                        </c:url>

                        <a href="${pageContext.request.contextPath}/staff/sales/orders"
                           class="nav-item ${activeStaffMenu == 'sales_orders' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'sales_orders'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                    <line x1="16" y1="13" x2="8" y2="13"></line>
                                    <line x1="16" y1="17" x2="8" y2="17"></line>
                                </svg>
                                <span>Quản lý đơn hàng</span>
                            </span>
                        </a>
                        <a href="<c:out value='${salesReconcileUrl}' />"
                           class="nav-item ${activeStaffMenu == 'sales_reconcile' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'sales_reconcile'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <rect x="2" y="5" width="20" height="14" rx="2"></rect>
                                    <line x1="2" y1="10" x2="22" y2="10"></line>
                                </svg>
                                <span>Chờ đối soát thanh toán</span>
                            </span>
                        </a>
                        <a href="${pageContext.request.contextPath}/staff/returns"
                           class="nav-item ${activeStaffMenu == 'returns' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'returns'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <polyline points="1 4 1 10 7 10"></polyline>
                                    <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                                </svg>
                                <span>Đổi trả &amp; Khiếu nại</span>
                            </span>
                        </a>
                        <a href="${pageContext.request.contextPath}/staff/consultations"
                           class="nav-item ${activeStaffMenu == 'consultations' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'consultations'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
                                </svg>
                                <span>Tư vấn cấu hình PC</span>
                            </span>
                        </a>
                        <a href="<c:out value='${salesCatalogUrl}' />"
                           class="nav-item ${activeStaffMenu == 'catalog_products' or activeStaffMenu == 'catalog_promotions' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'catalog_products' or activeStaffMenu == 'catalog_promotions'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                                <span>Tra cứu SP &amp; Voucher</span>
                            </span>
                        </a>
                    </c:if>

                    <c:if test="${staffRole == 'WAREHOUSE'}">
                        <c:url var="whLowUrl" value="/staff/warehouse">
                            <c:param name="stockFilter" value="low" />
                        </c:url>
                        <c:url var="whSuppliersUrl" value="/staff/catalog">
                            <c:param name="tab" value="suppliers" />
                        </c:url>

                        <a href="${pageContext.request.contextPath}/staff/warehouse"
                           class="nav-item ${activeStaffMenu == 'warehouse' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'warehouse'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                    <polyline points="12 12 20 7.5"></polyline>
                                    <polyline points="12 12 12 21"></polyline>
                                    <polyline points="12 12 4 7.5"></polyline>
                                </svg>
                                <span>Tồn kho &amp; Cảnh báo</span>
                            </span>
                        </a>
                        <a href="<c:out value='${whLowUrl}' />"
                           class="nav-item ${activeStaffMenu == 'warehouse_low' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'warehouse_low'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                                    <line x1="12" y1="9" x2="12" y2="13"></line>
                                    <line x1="12" y1="17" x2="12.01" y2="17"></line>
                                </svg>
                                <span>Hết / Sắp hết hàng</span>
                            </span>
                        </a>
                        <a href="${pageContext.request.contextPath}/staff/warehouse#inventoryTableTitle"
                           class="nav-item">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <polyline points="9 11 12 14 22 4"></polyline>
                                    <path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"></path>
                                </svg>
                                <span>Nhập kho &amp; Kiểm kê</span>
                            </span>
                        </a>
                        <a href="${pageContext.request.contextPath}/staff/warehouse#warehouseHistoryTitle"
                           class="nav-item">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <circle cx="12" cy="12" r="10"></circle>
                                    <polyline points="12 6 12 12 16 14"></polyline>
                                </svg>
                                <span>Lịch sử kho</span>
                            </span>
                        </a>
                        <a href="<c:out value='${whSuppliersUrl}' />"
                           class="nav-item ${activeStaffMenu == 'catalog_suppliers' or activeStaffMenu == 'catalog_products' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'catalog_suppliers' or activeStaffMenu == 'catalog_products'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <rect x="1" y="3" width="15" height="13" rx="1"></rect>
                                    <polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon>
                                    <circle cx="5.5" cy="18.5" r="2.5"></circle>
                                    <circle cx="18.5" cy="18.5" r="2.5"></circle>
                                </svg>
                                <span>Danh bạ nhà cung cấp</span>
                            </span>
                        </a>
                    </c:if>

                    <c:if test="${staffRole == 'TECHNICAL'}">
                        <c:url var="techReceivedUrl" value="/staff/technical"><c:param name="status" value="RECEIVED" /></c:url>
                        <c:url var="techProcessingUrl" value="/staff/technical"><c:param name="status" value="PROCESSING" /></c:url>
                        <c:url var="techHistoryUrl" value="/staff/technical"><c:param name="status" value="CLOSED" /></c:url>
                        <c:url var="techCatalogUrl" value="/staff/catalog"><c:param name="tab" value="products" /></c:url>

                        <a href="${pageContext.request.contextPath}/staff/technical"
                           class="nav-item ${activeStaffMenu == 'technical' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'technical'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                </svg>
                                <span>Tất cả phiếu bảo hành</span>
                            </span>
                        </a>
                        <a href="<c:out value='${techReceivedUrl}' />"
                           class="nav-item ${activeStaffMenu == 'technical_received' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'technical_received'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <circle cx="12" cy="12" r="10"></circle>
                                    <polyline points="12 6 12 12 16 14"></polyline>
                                </svg>
                                <span>Chờ tiếp nhận</span>
                            </span>
                        </a>
                        <a href="<c:out value='${techProcessingUrl}' />"
                           class="nav-item ${activeStaffMenu == 'technical_processing' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'technical_processing'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <circle cx="12" cy="12" r="3"></circle>
                                    <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.85 1 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"></path>
                                </svg>
                                <span>Đang kiểm tra / Sửa</span>
                            </span>
                        </a>
                        <a href="<c:out value='${techHistoryUrl}' />"
                           class="nav-item ${activeStaffMenu == 'technical_history' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'technical_history'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                                </svg>
                                <span>Lịch sử bảo hành</span>
                            </span>
                        </a>
                        <a href="<c:out value='${techCatalogUrl}' />"
                           class="nav-item ${activeStaffMenu == 'catalog_products' ? 'active' : ''}"
                           <c:if test="${activeStaffMenu == 'catalog_products'}">aria-current="page"</c:if>>
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                                <span>Tra cứu SP &amp; Thông số</span>
                            </span>
                        </a>
                    </c:if>

                    <div class="sidebar-divider" role="separator"></div>
                    <div class="nav-section-label">Điều hướng nhanh</div>
                    <a href="${pageContext.request.contextPath}/home" class="nav-item">
                        <span class="nav-item-label">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M3 10.5L12 3l9 7.5"></path>
                                <path d="M5 9.5V20a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5"></path>
                            </svg>
                            <span>Về trang chủ</span>
                        </span>
                    </a>
                </nav>

                <div class="sidebar-footer">
                    <form class="logout-form" method="post" action="${pageContext.request.contextPath}/logout">
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <button type="submit" class="btn-logout">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
                                <polyline points="16 17 21 12 16 7"></polyline>
                                <line x1="21" y1="12" x2="9" y2="12"></line>
                            </svg>
                            <span>Đăng xuất</span>
                        </button>
                    </form>
                </div>
            </div>
        </aside>
    </c:otherwise>
</c:choose>
