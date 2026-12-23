const notices = document.getElementById("notices");
const toast = document.getElementById("sale-toast");
// 이미 표시한 알림을 구분하기 위해 직전 조회의 알림 번호를 기억한다.
let previous;
let timer;

async function refreshSales() {
    try {
        const response = await fetch("/seller/notifications", {cache: "no-store"});
        if (response.redirected || response.status === 403) {
            notices.textContent = "판매자 로그인이 필요합니다.";
            return;
        }
        if (!response.ok) throw new Error();
        const sales = await response.json();
        // 첫 조회에서는 목록만 채우고 이후 새 판매 건을 팝업으로 띄운다.
        if (previous) {
            const fresh = sales.filter(sale => !previous.has(sale.id));
            if (fresh.length) {
                toast.textContent = fresh.map(sale => sale.message).join(" ");
                toast.hidden = false;
                clearTimeout(timer);
                timer = setTimeout(() => toast.hidden = true, 6000);
            }
        }
        previous = new Set(sales.map(sale => sale.id));
        notices.textContent = sales.length ? "" : "아직 판매 내역이 없습니다.";
        for (const sale of sales) {
            const row = document.createElement("div");
            row.textContent = sale.time + " · " + sale.message;
            notices.append(row);
        }
    } catch {
        notices.textContent = "알림을 다시 불러오는 중입니다.";
    }
    // 응답 처리가 끝나면 5초 뒤 다시 조회한다.
    setTimeout(refreshSales, 5000);
}

refreshSales();
