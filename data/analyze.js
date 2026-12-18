// Analisis data kabupaten/kota dari Wikidata
const r = require("./wikidata-kabkota.json").results.bindings;
const by = {};
for (const b of r) {
  const code = b.code.value;
  const e = by[code] ||= { code, items: new Set(), names: new Set(), classes: new Set(), coords: new Set(), caps: {} };
  e.items.add(b.item.value.split("/").pop()); e.names.add(b.itemLabel.value);
  if (b.class) e.classes.add(b.class.value.split("/").pop());
  if (b.coord) e.coords.add(b.coord.value);
  if (b.capitalLabel) (e.caps[b.capitalLabel.value] ||= new Set()).add(b.capCoord ? b.capCoord.value : "-");
}
const all = Object.values(by);
const provs = {}; for (const e of all) provs[e.code.slice(0, 2)] = (provs[e.code.slice(0, 2)] || 0) + 1;
console.log("codes", all.length, "provinces", Object.keys(provs).length);
console.log(Object.entries(provs).map(([p, n]) => p + ":" + n).join(" "));
console.log("multi item:", all.filter(e => e.items.size > 1).map(e => e.code + "=" + [...e.names].join("|")).join("; "));
console.log("no coord:", all.filter(e => !e.coords.size).map(e => e.code + " " + [...e.names]).join("; "));
console.log("no capital coord:", all.filter(e => !Object.values(e.caps).some(s => [...s].some(c => c != "-"))).map(e => e.code + " " + [...e.names]).join("; "));
const ours = new Set(["Q3191695", "Q3199141"]);
console.log("other classes:", all.filter(e => ![...e.classes].some(c => ours.has(c))).map(e => e.code + " " + [...e.names] + " " + [...e.classes]).join("; "));
module.exports = all;
