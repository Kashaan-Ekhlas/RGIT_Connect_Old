const subjects2 = {
  "Sem I": ["AM-1", "Applied Physics I", "Applied Chemistry I", "C", "EM"],
  "Sem II": ["DSA", "AM-II", "EG", "Python", "Applied Physics II", "Applied Chemistry II"],
  "Sem III": ["EM III", "DSGT", "FSJP", "COA", "AOA", "ED"],
};

const semesterEl = document.getElementById('semester');
const subjectEl = document.getElementById('subject');

function populateSubjects2() {
  const list = subjects2[semesterEl.value] || [];
  subjectEl.innerHTML = '<option value="">All Subjects</option>';
  list.forEach(s => {
    const opt = document.createElement('option');
    opt.textContent = s; opt.value = s; subjectEl.appendChild(opt);
  });
}
semesterEl.addEventListener('change', populateSubjects2);
populateSubjects2();

document.getElementById('go').addEventListener('click', async () => {
  const q = document.getElementById('q').value;
  const semester = semesterEl.value || '';
  const subject = subjectEl.value || '';
  const params = new URLSearchParams();
  if (q) params.set('q', q);
  if (semester) params.set('semester', semester);
  if (subject) params.set('subject', subject);
  const res = await fetch('/api/resources/search?' + params.toString());
  const data = await res.json();
  const tbody = document.querySelector('#results tbody');
  tbody.innerHTML = '';
  data.forEach(r => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${r.topic}</td><td>${r.uploaderUsername || ''}</td><td>${r.semester}</td><td>${r.subject}</td>
      <td><a href="/api/resources/download/${r.id}"><button>Download</button></a></td>`;
    tbody.appendChild(tr);
  });
});