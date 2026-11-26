# Clinical Data Cleaning, SQL Validation & AI Retrieval Pipeline

An end-to-end data engineering and information retrieval project built in Python and SQLite. This pipeline takes raw tabular clinical records (`diabetes.xlsx`), cleans invalid entries, validates data integrity using SQL queries, converts structured rows into natural-language documents, and benchmarks **Keyword Search (TF-IDF)** against **AI Vector Search (Sentence Embeddings)**.

![Pipeline Results](diabetes_datagraph.png)

## What This Project Does

1. **Data Cleaning & Structuring (`pandas` & Python):**
   - Loads 768 patient records and replaces biologically impossible `0` values in key medical fields (`Glucose`, `BloodPressure`, `SkinThickness`, `Insulin`, `BMI`) with each column's valid median.
   - Transforms each cleaned numeric row into a structured text summary ready for AI retrieval pipelines.

2. **Database Loading & Quality Checks (`SQLite`):**
   - Loads the cleaned dataset into a relational SQLite database (`patients` table).
   - Runs SQL completeness and aggregation checks to confirm `0` invalid/null rows remain and verify average glucose and BMI distributions across diagnosis outcomes.

3. **Retrieval Pipeline Comparison (`scikit-learn` & `sentence-transformers`):**
   - **Method A (Keyword Search):** Uses `TfidfVectorizer` and cosine similarity to match user queries by exact word overlap.
   - **Method B (AI Vector Search):** Uses `all-MiniLM-L6-v2` embeddings and cosine similarity to match user queries by semantic meaning (e.g., matching *"high blood sugar"* to `"Glucose"`).

4. **Data Visualization (`matplotlib`):**
   - Plots an overlapping distribution histogram of cleaned glucose levels by patient outcome.
   - Plots a side-by-side bar chart comparing retrieval accuracy between Keyword Search and AI Vector Search.

## Key Findings

- **Data Quality:** SQL validation confirmed all missing/zero entries were resolved across all 768 patient records before indexing.
- **Retrieval Performance:** AI Vector Embeddings outperformed TF-IDF keyword matching on natural-language queries because embeddings capture semantic synonyms (such as *"blood sugar"* vs. *"glucose"* and *"no diabetes"* vs. *"Diabetes Negative"*), whereas keyword search relies strictly on exact word overlap.

## Repository Contents

- `diabietes_analysis.ipynb`  — Full Jupyter/Colab notebook containing data cleaning, SQL checks, retrieval benchmarking, and plotting code.
- `diabetes.xlsx` — Raw clinical dataset (768 records, 9 features).
- `diabetes_datagraph.png` — Visualization of cleaned data distributions and search accuracy results.

## How to Run

1. Open `diabietes_analysis.ipynb` in Google Colab or Jupyter Notebook.
2. Upload `diabetes.xlsx` to your working directory.
3. Install dependencies and run all cells:
   ```bash
   pip install pandas openpyxl sentence-transformers scikit-learn matplotlib
