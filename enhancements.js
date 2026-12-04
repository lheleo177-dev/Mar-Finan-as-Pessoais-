/* Reservas, detalhamento privado de faturas e retorno seguro do aviso por e-mail. */
const baseAssetsRender = renderAssets;
renderAssets = function () {
  baseAssetsRender();
  const assets = data.assets || [];
  const isReserve = a => a.type === 'reserve' || a.type === 'crypto' || /caixinha/i.test(a.name || '');
  const reserve = assets.filter(isReserve).reduce((sum, a) => sum + Number(a.value || 0), 0);
  const available = assets.filter(a => !isReserve(a)).reduce((sum, a) => sum + Number(a.value || 0), 0);
  for (const [id, value] of [['reserve-value', reserve], ['asset-reserve-total', reserve], ['asset-available-total', available], ['balance-value', available]]) {
    const element = document.getElementById(id);
    if (element) element.textContent = BRL.format(value);
  }
};

function showInvoiceDetails(id) {
  const bill = data.bills.find(b => b.id === id);
  const info = bill?.invoiceDetails;
  if (!info) return;
  const rows = (info.transactions || []).map(t => `<tr><td>${esc(t.date)}</td><td>${esc(t.description)}</td><td style="text-align:right">${BRL.format(t.amount)}</td></tr>`).join('');
  showModal(`Detalhes - ${esc(bill.name)}`, `
    <p>Vencimento: <strong>${fmtDate(bill.due)}</strong> � Total: <strong>${BRL.format(bill.amount)}</strong></p>
    <p>Per�odo: ${esc(info.period)} � Compras: ${BRL.format(info.purchases)} � Outros lan�amentos: ${BRL.format(info.otherEntries)}</p>
    <p>Fatura anterior: ${BRL.format(info.previousInvoice)} � Pagamento anterior: ${BRL.format(info.previousPayment)}</p>
    <p>Pagamento m�nimo: ${BRL.format(info.minimumPayment)}. Pr�xima fatura em aberto na emiss�o: ${BRL.format(info.nextStatementOpen)}.</p>
    <div style="max-height:42vh;overflow:auto"><table style="width:100%;border-collapse:collapse"><tbody>${rows}</tbody></table></div>
    <p class="field-hint">Os lan�amentos s�o o detalhamento desta fatura e n�o entram novamente nas despesas.</p>
    <div class="modal-actions"><button type="button" class="secondary-btn" data-close>Fechar</button></div>`);
}

const baseBillsRender = renderBills;
renderBills = function () {
  baseBillsRender();
  const visibleBills = data.bills.filter(b => inMonth(b.due))
    .filter(b => billFilter === 'all' || (billFilter === 'paid' ? b.paid : !b.paid))
    .sort((a, b) => a.due.localeCompare(b.due));
  const rows = document.querySelectorAll('#bill-table .bill-row');
  visibleBills.forEach((bill, index) => {
    if (!bill.invoiceDetails || !rows[index]) return;
    const action = rows[index].querySelector('.bill-actions');
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'bill-action doc-action';
    button.textContent = 'Detalhes';
    button.onclick = () => showInvoiceDetails(bill.id);
    action?.append(button);
  });
};

function confirmPaymentFromEmail() {
  const params = new URLSearchParams(location.search);
  const id = params.get('payBill');
  if (!id || !currentUser) return;
  const bill = data.bills.find(b => b.id === id);
  if (!bill) return;
  currentMonth = bill.due.slice(0, 7);
  document.getElementById('month-label').textContent = monthName(monthDate());
  showView('bills');
  if (bill.paid) return;
  showModal('Confirmar pagamento', `<p>Voc� pagou <strong>${esc(bill.name)}</strong> no valor de <strong>${BRL.format(bill.amount)}</strong>?</p><p class="field-hint">Esta a��o atualiza seu controle financeiro. O banco n�o informa automaticamente se o pagamento foi feito.</p><div class="modal-actions"><button type="button" class="secondary-btn" data-close>Agora n�o</button><button type="button" class="primary-btn" id="confirm-email-payment">Fatura paga</button></div>`);
  document.getElementById('confirm-email-payment').onclick = () => {
    bill.paid = true;
    bill.paidAt = new Date().toISOString();
    save();
    document.getElementById('modal-root').innerHTML = '';
    params.delete('payBill');
    history.replaceState(null, '', location.pathname + (params.toString() ? '?' + params : '') + location.hash);
  };
}

const baseCloudLoad = loadCloudData;
loadCloudData = async function (user) {
  await baseCloudLoad(user);
  confirmPaymentFromEmail();
};


const alertsButton = document.createElement('button');
alertsButton.type = 'button';
alertsButton.className = 'secondary-btn';
alertsButton.textContent = 'Registros do Android';
alertsButton.onclick = async () => {
  if (!currentUser) return;
  const owner = currentUser.id;
  const {data: records, error} = await supabaseClient.from('card_notification_records')
    .select('bank,kind,amount_cents,observed_at').eq('user_id',owner)
    .order('observed_at',{ascending:false}).limit(100);
  if (currentUser?.id !== owner) return;
  const body = error ? 'Falha ao carregar o histórico.' : records.length ?
    records.map(record => '<p><strong>'+esc(record.bank)+' · '+esc(record.kind)+'</strong> · '+BRL.format(record.amount_cents/100)+'<br>'+esc(new Date(record.observed_at).toLocaleString('pt-BR'))+'</p>').join('') :
    'Nenhum registro sincronizado. No aplicativo Android, toque em Sincronizar registros com minha conta.';
  showModal('Registros do Android','<div style="max-height:60vh;overflow:auto">'+body+'</div>');
};
document.querySelector('#bills-view .page-intro')?.append(alertsButton);
