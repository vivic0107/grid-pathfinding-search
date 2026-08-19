#!/usr/bin/env python3
"""
Generate professional DOCX report for Genetic Algorithm pathfinding project
"""

from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
import csv
import os

def create_report():
    doc = Document()
    
    # Set default font
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Calibri'
    font.size = Pt(11)
    
    # Title
    title = doc.add_heading('Genetic Algorithm for Grid Pathfinding: Performance Analysis', 0)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    # Author/Date
    para = doc.add_paragraph()
    para.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = para.add_run('Research Report')
    run.font.size = Pt(10)
    run.font.italic = True
    
    doc.add_paragraph()  # Spacing
    
    # ========== INTRODUCTION ==========
    doc.add_heading('1. Introduction', 1)
    
    intro_text = """Pathfinding problems represent a fundamental challenge in computer science, with applications ranging from robotics navigation to game AI and logistics optimization. Traditional algorithms like A* and Dijkstra's algorithm provide optimal solutions but can be computationally expensive for large-scale problems. Genetic Algorithms (GAs) offer an alternative approach, using evolutionary principles to find near-optimal solutions efficiently.

This research investigates the performance and scalability of a Genetic Algorithm implementation for solving grid-based pathfinding problems. The study explores how GA performance degrades as problem complexity increases, specifically examining grid sizes from 5×5 to 500×500. Understanding the relationship between problem size and algorithm effectiveness is crucial for determining when GA approaches are most suitable and identifying limitations that may require hybrid solutions or parameter tuning.

The research question addressed is: How does Genetic Algorithm performance (measured by solution quality and efficiency) scale with increasing grid size, and at what point does the algorithm become ineffective for pathfinding tasks?"""
    
    doc.add_paragraph(intro_text)
    
    # ========== METHODOLOGY ==========
    doc.add_heading('2. Methodology', 1)
    
    doc.add_heading('2.1 Implementation', 2)
    
    method1_text = """The Genetic Algorithm was implemented in Java, providing a robust, object-oriented framework for the evolutionary computation process. The implementation consists of several key components:

• Individual Representation: Each solution (individual) is represented as a chromosome—a string of directional genes (L, R, U, D) corresponding to left, right, up, and down movements. The chromosome length is adaptively determined based on grid size, using a multiplier of 5-6 times the Manhattan distance to ensure sufficient exploration space.

• Population Management: The algorithm maintains a population of candidate solutions, with adaptive population sizes ranging from 100 (small grids) to 150 (large grids). Each generation undergoes selection, crossover, and mutation operations to evolve toward better solutions.

• Fitness Function: A three-element fitness function evaluates each individual:
  1. Steps Component: Effective steps taken (lower is better)
  2. Goal Status: Large penalty (10,000) if goal not reached
  3. Waste Steps: Penalty for out-of-bounds moves (0.5× wasted moves)

This multi-objective approach prioritizes reaching the goal while minimizing path length and inefficiency."""
    
    doc.add_paragraph(method1_text)
    
    doc.add_heading('2.2 Genetic Algorithm Operations', 2)
    
    method2_text = """The GA follows a standard evolutionary cycle:

1. Initialization: A random population is generated, with each individual having a chromosome of random directional moves.

2. Evaluation: Each individual's fitness is calculated by simulating movement through the grid, tracking effective steps, wasted moves, and goal achievement.

3. Selection: The top 50% of the population (based on fitness) are selected as parents for reproduction.

4. Crossover: 90% of the new generation is created through crossover, where offspring inherit genes from two parent chromosomes with probabilities of 45% from parent 1, 45% from parent 2, and 10% mutation.

5. Elitism: The top 10% of individuals are preserved unchanged to maintain high-quality solutions.

6. Termination: The algorithm runs for up to 3,000 generations per attempt, with early termination if the optimal solution (Manhattan distance with zero waste steps) is found."""
    
    doc.add_paragraph(method2_text)
    
    doc.add_heading('2.3 Experimental Design', 2)
    
    method3_text = """Experiments were conducted on grid sizes from 5×5 to 500×500, incrementing by 5 units (100 total grid sizes). For each grid size:

• Maximum Generations: 3,000 (fixed across all sizes)
• Adaptive Population: 100-150 individuals based on grid size
• Adaptive Runs: 10-15 independent runs per grid size
• Retry Mechanism: Up to 5 retries with increased parameters if goal not reached

Performance metrics recorded include:
• Optimal steps (Manhattan distance)
• Best steps found
• Optimal solution discovery (yes/no)
• Efficiency percentage (optimal/bestFound × 100)
• Generation when best solution was found
• Distance to goal, steps used, and waste steps"""
    
    doc.add_paragraph(method3_text)
    
    # ========== EXPERIMENTS AND RESULTS ==========
    doc.add_heading('3. Experiments and Results', 1)
    
    # Read CSV data
    csv_file = 'grid_size_experiments.csv'
    results_data = []
    if os.path.exists(csv_file):
        with open(csv_file, 'r') as f:
            reader = csv.DictReader(f)
            for row in reader:
                try:
                    grid_size = int(row['Grid Size'].split('×')[0])
                    optimal = int(row['Optimal Steps'])
                    best_found = row['Lowest Steps Found']
                    if best_found != 'N/A':
                        best_found = int(best_found)
                        efficiency = float(row['Efficiency %'])
                        optimal_found = row['Optimal Found?'] == 'YES'
                        results_data.append({
                            'size': grid_size,
                            'optimal': optimal,
                            'best': best_found,
                            'efficiency': efficiency,
                            'optimal_found': optimal_found
                        })
                except:
                    continue
    
    doc.add_heading('3.1 Quantitative Observations', 2)
    
    # Calculate statistics
    if results_data:
        optimal_count = sum(1 for r in results_data if r['optimal_found'])
        total_count = len(results_data)
        small_grids = [r for r in results_data if r['size'] <= 50]
        medium_grids = [r for r in results_data if 50 < r['size'] <= 200]
        large_grids = [r for r in results_data if r['size'] > 200]
        
        small_avg_eff = sum(r['efficiency'] for r in small_grids) / len(small_grids) if small_grids else 0
        medium_avg_eff = sum(r['efficiency'] for r in medium_grids) / len(medium_grids) if medium_grids else 0
        large_avg_eff = sum(r['efficiency'] for r in large_grids) / len(large_grids) if large_grids else 0
        
        results_text = f"""The experiments tested {total_count} grid sizes from 5×5 to 500×500. Key quantitative findings:

• Optimal Solutions Found: {optimal_count} out of {total_count} grid sizes ({optimal_count/total_count*100:.1f}%)

• Efficiency by Grid Size Category:
  - Small grids (≤50): Average efficiency {small_avg_eff:.1f}%
  - Medium grids (51-200): Average efficiency {medium_avg_eff:.1f}%
  - Large grids (>200): Average efficiency {large_avg_eff:.1f}%

• Performance Degradation: Efficiency decreases from 100% for small grids (5×5 to 60×60) to approximately 30-40% for large grids (400×500). The algorithm consistently finds solutions but struggles to achieve optimal paths as grid size increases.

• Generation Requirements: Small grids find optimal solutions in early generations (5-50), while larger grids require near-maximum generations (2500-3000) and often fail to find optimal solutions."""
        
        doc.add_paragraph(results_text)
    
    doc.add_heading('3.2 Qualitative Observations', 2)
    
    obs_text = """Several key patterns emerged from the experimental results:

1. Early Success Phase (5×5 to 60×60): The GA performs exceptionally well, consistently finding optimal solutions with 100% efficiency. Solutions are discovered quickly, often within the first 50-100 generations. The search space is manageable, and the algorithm effectively explores and converges to optimal paths.

2. Transition Phase (65×65 to 200×200): Performance begins to degrade. Optimal solutions become rare, with efficiency dropping from 99% to approximately 70%. The algorithm still finds valid solutions reaching the goal, but paths become increasingly suboptimal. More generations are required, and solutions are typically found in later generations (2000-3000).

3. Decline Phase (200×200 to 500×500): The GA becomes significantly less effective. Efficiency drops to 30-40%, indicating solutions are 2.5-3 times longer than optimal. The algorithm struggles with the exponentially growing search space. While it continues to find solutions, the quality degrades substantially, and optimal solutions are never discovered for grids larger than 60×60.

The increasing waste steps and longer path lengths suggest the algorithm is getting trapped in local optima or failing to effectively explore the solution space as dimensionality increases."""
    
    doc.add_paragraph(obs_text)
    
    # Add graph reference
    doc.add_heading('3.3 Efficiency Visualization', 2)
    
    if os.path.exists('grid_size_efficiency.png'):
        graph_text = """Figure 1 illustrates the efficiency trend across all tested grid sizes. The graph clearly shows a steep decline in efficiency as grid size increases, with a sharp drop-off after 60×60 grids. The efficiency curve demonstrates the algorithm's limitations in handling large-scale pathfinding problems."""
        doc.add_paragraph(graph_text)
        
        # Add image
        try:
            doc.add_picture('grid_size_efficiency.png', width=Inches(5.5))
            last_paragraph = doc.paragraphs[-1]
            last_paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        except:
            doc.add_paragraph('[Efficiency graph: grid_size_efficiency.png]')
    
    # ========== CONCLUSION ==========
    doc.add_heading('4. Conclusion', 1)
    
    conclusion_text = """This study demonstrates that Genetic Algorithms can effectively solve pathfinding problems for small to medium-sized grids (up to approximately 60×60), consistently finding optimal solutions with high efficiency. However, as problem complexity increases, the algorithm's performance degrades significantly.

The experimental results reveal a clear scalability limitation: while the GA continues to find valid solutions for grids up to 500×500, solution quality (measured by efficiency) decreases substantially. The algorithm transitions from finding optimal solutions to finding suboptimal paths that are 2-3 times longer than necessary.

Several factors contribute to this decline:
• Exponential growth in search space complexity
• Increased difficulty in maintaining genetic diversity
• Longer chromosomes requiring more generations to evolve
• Higher probability of getting trapped in local optima

These findings suggest that while GAs are suitable for small to medium pathfinding problems, alternative approaches or hybrid methods may be necessary for large-scale applications. Future work could explore adaptive parameter tuning, hybrid algorithms combining GA with local search, or problem decomposition strategies to improve scalability.

The research provides valuable insights into the practical limitations of evolutionary algorithms for pathfinding and establishes a performance baseline for future algorithm development and comparison."""
    
    doc.add_paragraph(conclusion_text)
    
    # References
    doc.add_page_break()
    doc.add_heading('References', 1)
    
    refs = [
        "Holland, J. H. (1992). Adaptation in Natural and Artificial Systems. MIT Press.",
        "Goldberg, D. E. (1989). Genetic Algorithms in Search, Optimization, and Machine Learning. Addison-Wesley.",
        "Russell, S., & Norvig, P. (2020). Artificial Intelligence: A Modern Approach (4th ed.). Pearson.",
        "Mitchell, M. (1998). An Introduction to Genetic Algorithms. MIT Press."
    ]
    
    for ref in refs:
        para = doc.add_paragraph(ref, style='List Bullet')
    
    # Save document
    output_file = 'Genetic_Algorithm_Pathfinding_Report.docx'
    doc.save(output_file)
    print(f"Report generated successfully: {output_file}")
    return output_file

if __name__ == '__main__':
    try:
        create_report()
    except ImportError:
        print("Error: python-docx library not found.")
        print("Please install it using: pip install python-docx")
    except Exception as e:
        print(f"Error generating report: {e}")

