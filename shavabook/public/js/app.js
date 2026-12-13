// SHAvaBook client glue: votes and post deletion via fetch() + JSON bodies.
document.addEventListener("click", async (event) => {
    const vote = event.target.closest(".vote");
    if (vote) {
        const kind = vote.classList.contains("like") ? "like" : "dislike";
        await fetch("/posts/" + vote.dataset.id + "/vote", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ vote: kind })
        });
        location.reload();
        return;
    }

    const del = event.target.closest(".post-delete");
    if (del) {
        if (!confirm("Delete this post?")) return;
        const res = await fetch("/posts/" + del.dataset.id, { method: "DELETE" });
        if (res.ok) location.reload();
    }
});
