# Tài liệu tham khảo

Danh mục tài liệu tham khảo của khóa luận *Giải pháp tối ưu nguyên liệu trong bài toán cắt thanh nan cửa cuốn*, kèm **chỉ dẫn cụ thể** cho từng trích dẫn: câu nào trong khóa luận dùng tài liệu, ở trang nào của tài liệu, và nguyên văn đoạn được trích.

- Số `[n]` trùng với số trong mục "Tài liệu tham khảo" của khóa luận. Mọi trích dẫn đều nằm ở Chương 2.
- **Trang** là số trang in trên tạp chí, không phải số trang của tệp PDF.
- Mỗi bài báo và tiêu chuẩn có **tệp PDF gốc trong thư mục này, phần được trích đã tô vàng**. Link có đuôi `#page=N` mở thẳng đúng trang trong bản PDF trên mạng.
- Tài liệu kỹ thuật [5]–[17] là trang web chính thức; mỗi link trỏ đúng trang chứa nội dung được trích.
- Bản BibTeX: [`references.bib`](references.bib). Thông tin xuất bản của các bài báo đã đối chiếu với Crossref.

**Về bản PDF.** Các tệp PDF bài báo được kèm để hội đồng đối chiếu trích dẫn. Bản quyền các bài báo thuộc nhà xuất bản (INFORMS, Elsevier, SIAM); các tệp chỉ phục vụ việc đánh giá khóa luận. RFC 7519 được phép sao chép nguyên văn theo giấy phép của IETF Trust.

## Mục lục

| [n] | Tài liệu | Dùng ở khóa luận | Tệp |
|---|---|---|---|
| [1] | [Gilmore & Gomory 1961](#1-gilmore1961) | Mục 2.2, 2.3.1 | [gilmore1961.pdf](gilmore1961.pdf) |
| [2] | [Wäscher, Haußner & Schumann 2007](#2-waescher2007) | Mục 2.2 | [waescher2007.pdf](waescher2007.pdf) |
| [3] | [Johnson và cộng sự 1974](#3-johnson1974) | Mục 2.3.2 | [johnson1974.pdf](johnson1974.pdf) |
| [4] | [RFC 7519 — JSON Web Token](#4-rfc7519) | Mục 2.4 | [RFC7519-JSON-Web-Token.pdf](RFC7519-JSON-Web-Token.pdf) |
| [5]–[17] | [Tài liệu kỹ thuật chính thức](#tài-liệu-kỹ-thuật-chính-thức) | Bảng 2.2, mục 2.4 | trang web |

---

## Bài báo khoa học

### [1] gilmore1961

P. C. Gilmore, R. E. Gomory (1961). A Linear Programming Approach to the Cutting-Stock Problem. *Operations Research* 9(6), 849–859.
DOI: [10.1287/opre.9.6.849](https://doi.org/10.1287/opre.9.6.849) · JSTOR: <https://www.jstor.org/stable/167051>  
Tệp: [gilmore1961.pdf](gilmore1961.pdf) (bản JSTOR, đã tô vàng; trang PDF 1 là bìa JSTOR, trang in 849 = trang PDF 2, trang in 850 = trang PDF 3, trang in 853 = trang PDF 6)

**Dùng ở mục 2.2**: định nghĩa bài toán cắt vật liệu kinh điển; mục tiêu là cực tiểu chi phí, khi mọi thanh cùng giá thì là cực tiểu số thanh. Công thức (2.1) là dạng rút gọn của mô hình ở trang 850 khi mọi thanh cùng giá (mọi c_j = 1).

| Trang | Nguyên văn |
|---|---|
| 849 | "The cutting-stock problem is the problem of filling an order at minimum cost for specified numbers of lengths of material to be cut from given stock lengths of given cost." |
| 850 | "By assigning a variable to each of the possible activities that cut ordered lengths ℓ₁, …, ℓₘ from stock lengths L₁, …, L_k, the cutting stock problem can be posed as an integer linear programming problem […] The variables x₁, …, xₙ assigned to activities must satisfy m inequalities: a_i1 x₁ + a_i2 x₂ + … + a_in xₙ ≥ N_i […] The cost function to be minimized is then c₁x₁ + c₂x₂ + … + cₙxₙ" |

**Dùng ở mục 2.3.1**: phương pháp sinh cột không cần liệt kê trước toàn bộ mẫu cắt, cho nghiệm của bài toán đã bỏ ràng buộc số nguyên rồi làm tròn.

| Trang | Nguyên văn |
|---|---|
| 849 | "When expressed as an integer programming problem the large number of variables involved generally makes computation infeasible." |
| 849 | "… we simply create a useful column by solving an auxiliary problem. […] the auxiliary problem will be of the integer programming variety, but of such a special type (the 'knapsack' type) that it is solvable by several methods" |
| 850 | "If the restriction were removed, then a solution to the cutting-stock problem would in general be noninteger. Given a noninteger solution there are several traditional ways that one can determine an integer approximate solution; for example, one can round up to the nearest integer …" |
| 853 | "Since the problem of maximizing b₁a₁ + … + bₘaₘ subject to (6) is a generalization of the knapsack problem, it can be solved by dynamic programming …" |

### [2] waescher2007

G. Wäscher, H. Haußner, H. Schumann (2007). An improved typology of cutting and packing problems. *European Journal of Operational Research* 183(3), 1109–1130.
DOI: [10.1016/j.ejor.2005.12.047](https://doi.org/10.1016/j.ejor.2005.12.047) · Bản PDF trên trang của bộ môn tác giả (Đại học Otto-von-Guericke Magdeburg): [typology-EGOTEC.pdf](https://www.mansci.ovgu.de/mansci_media/publikationen/2007/typology-EGOTEC-5t0pvr6fjifln4r4oav60tt612.pdf)  
Tệp: [waescher2007.pdf](waescher2007.pdf) (đã tô vàng; trang in = trang PDF + 1108)

**Dùng ở mục 2.2**: phân loại bài toán cắt và xếp theo số chiều; bài toán của khóa luận là bài toán một chiều với nhiều độ dài thanh (MSSCSP).

| Trang | Mở trang | Nguyên văn |
|---|---|---|
| 1112 | [PDF trang 4](https://www.mansci.ovgu.de/mansci_media/publikationen/2007/typology-EGOTEC-5t0pvr6fjifln4r4oav60tt612.pdf#page=4) | "Five criteria will be used here for the definition of combined problem types of C&P problems, namely "dimensionality", "kind of assignment", "assortment of large objects", "assortment of small items", and "shape of the small items"." |
| 1114 | [PDF trang 6](https://www.mansci.ovgu.de/mansci_media/publikationen/2007/typology-EGOTEC-5t0pvr6fjifln4r4oav60tt612.pdf#page=6) | Mục 5.1 *Dimensionality*: "We distinguish between one-, two-, and three-dimensional problems." |
| 1119 | [PDF trang 11](https://www.mansci.ovgu.de/mansci_media/publikationen/2007/typology-EGOTEC-5t0pvr6fjifln4r4oav60tt612.pdf#page=11) | Hình 8 *Intermediate types of the cutting stock problem*: "weakly heterogeneous assortment of large objects ⇒ Multiple Stock Size Cutting Stock Problem" |

Số chiều là **một trong năm** tiêu chí phân loại của Wäscher và cộng sự.

### [3] johnson1974

D. S. Johnson, A. Demers, J. D. Ullman, M. R. Garey, R. L. Graham (1974). Worst-Case Performance Bounds for Simple One-Dimensional Packing Algorithms. *SIAM Journal on Computing* 3(4), 299–325.
DOI: [10.1137/0203025](https://doi.org/10.1137/0203025) · Bản PDF trên trang lưu trữ bài báo của đồng tác giả R. L. Graham (UC San Diego): [74_04_one_dimensional_packing.pdf](https://mathweb.ucsd.edu/~ronspubs/74_04_one_dimensional_packing.pdf)  
Tệp: [johnson1974.pdf](johnson1974.pdf) (đã tô vàng; trang in 299 = trang PDF 1)

**Dùng ở mục 2.3.2**: định nghĩa First Fit, Best Fit và cận 17/10·L* + 2.

| Trang | Mở trang | Nguyên văn |
|---|---|---|
| 299 | [PDF trang 1](https://mathweb.ucsd.edu/~ronspubs/74_04_one_dimensional_packing.pdf#page=1) | "place the elements of L into a minimum number L* of "bins" so that no bin contains numbers whose sum exceeds 1." |
| 299 | [PDF trang 1](https://mathweb.ucsd.edu/~ronspubs/74_04_one_dimensional_packing.pdf#page=1) | "The first-fit algorithm places each number, in succession, into the first bin in which it fits. The best-fit algorithm places each number, in succession, into the most nearly full bin in which it fits." |
| 299 | [PDF trang 1](https://mathweb.ucsd.edu/~ronspubs/74_04_one_dimensional_packing.pdf#page=1) | "We show that neither the first-fit nor the best-fit algorithm will ever use more than (17/10)L* + 2 bins." |

## Tiêu chuẩn

### [4] rfc7519

M. Jones, J. Bradley, N. Sakimura (2015). *JSON Web Token (JWT)*. RFC 7519, IETF. DOI: [10.17487/RFC7519](https://doi.org/10.17487/RFC7519) · <https://www.rfc-editor.org/rfc/rfc7519>  
Tệp: [RFC7519-JSON-Web-Token.pdf](RFC7519-JSON-Web-Token.pdf) (chuyển nguyên văn từ bản văn bản chính thức <https://www.rfc-editor.org/rfc/rfc7519.txt>, giữ đúng phân trang của RFC; đã tô vàng)

**Dùng ở mục 2.4**: hệ thống xác thực bằng JWT.

| Trang | Nguyên văn |
|---|---|
| 1 (*Abstract*) | "JSON Web Token (JWT) is a compact, URL-safe means of representing claims to be transferred between two parties." |

## Tài liệu kỹ thuật chính thức

Các trích dẫn này đứng cạnh **tên công nghệ** trong Bảng 2.2 (mục 2.4). Mỗi link trỏ tới đúng trang tài liệu chính thức nói về chức năng mà hệ thống dùng. Cột "Vai trò" của Bảng 2.2 mô tả cách hệ thống của khóa luận dùng công nghệ; phần đó được chứng minh bằng mã nguồn trong [`src/`](../src). Truy cập và đối chiếu ngày 26-11-2026.

| [n] | Công nghệ | Trang được trích | Nguyên văn trên trang |
|---|---|---|---|
| [5] | Spring Boot | [Servlet Web Applications](https://docs.spring.io/spring-boot/reference/web/servlet.html) | "If you want to build servlet-based web applications, you can take advantage of Spring Boot's auto-configuration for Spring MVC or Jersey." |
| [6] | Spring Security | [Method Security](https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html) | "In addition to modeling authorization at the request level, Spring Security also supports modeling at the method level." (ví dụ trên trang: `@PreAuthorize("hasRole('ADMIN')")`) |
| [7] | Spring Data JPA | [Core concepts](https://docs.spring.io/spring-data/jpa/reference/repositories/core-concepts.html) | "The central interface in the Spring Data repository abstraction is `Repository`." |
| [8] | Flyway | [Versioned migrations](https://documentation.red-gate.com/flyway/flyway-concepts/migrations/versioned-migrations) | "Versioned migrations are applied to a target database in order exactly once." |
| [9] | MySQL 8.0 | [InnoDB and the ACID Model](https://dev.mysql.com/doc/refman/8.0/en/mysql-acid.html) | "MySQL includes components such as the InnoDB storage engine that adhere closely to the ACID model …" |
| [10] | Apache POI | [POI-HSSF and POI-XSSF/SXSSF](https://poi.apache.org/components/spreadsheet/) | "XSSF is the POI Project's pure Java implementation of the Excel 2007 OOXML (.xlsx) file format." |
| [11] | React | [Build a React app from Scratch](https://react.dev/learn/build-a-react-app-from-scratch) | "Single-page apps (SPA) load a single HTML page and dynamically updates the page as the user interacts with the app." |
| [12] | TypeScript | [TypeScript for the New Programmer](https://www.typescriptlang.org/docs/handbook/typescript-from-scratch.html) | "TypeScript checks a program for errors before execution, and does so based on the kinds of values, making it a static type checker." |
| [13] | Ant Design | [Components Overview](https://ant.design/components/overview) | "antd provides plenty of UI components to enrich your web applications …" (trang liệt kê Table, Form) |
| [14] | Recharts | [Recharts](https://recharts.github.io/en-US/) | "A composable charting library built on React components" |
| [15] | Docker Compose | [Docker Compose](https://docs.docker.com/compose/) | "Docker Compose is a tool for defining and running multi-container applications." |
| [16] | Testcontainers | [MySQL Module](https://java.testcontainers.org/modules/databases/mysql/) | "You can start a MySQL container instance from any Java application …" |
| [17] | GitHub Actions | [Understanding GitHub Actions](https://docs.github.com/en/actions/get-started/understand-github-actions) | "GitHub Actions is a continuous integration and continuous delivery (CI/CD) platform that allows you to automate your build, test, and deployment pipeline." |
