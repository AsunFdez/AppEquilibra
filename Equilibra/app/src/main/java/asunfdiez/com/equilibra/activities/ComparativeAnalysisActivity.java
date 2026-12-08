package asunfdiez.com.equilibra.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import java.util.List;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.adapters.ComparativeAnalysisAdapter;
import asunfdiez.com.equilibra.databinding.ActivityComparativeAnalysisBinding;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;
import asunfdiez.com.equilibra.viewmodels.ComparativeAnalysisViewModel;
import asunfdiez.com.equilibra.utils.ExpenseListDialog;

/**
 * Actividad responsable de mostrar la pantalla de análisis comparativo.
 * <p>
 * Esta clase sigue el patrón de arquitectura MVVM, actuando como la Vista que observa
 * los cambios de datos provenientes de {@link ComparativeAnalysisViewModel} y los muestra en un RecyclerView
 * utilizando {@link ComparativeAnalysisAdapter}. Gestiona las interacciones del usuario, tales como
 * alternar entre tipos de periodo, seleccionar filtros específicos de periodo y mostrar el desglose
 * de gastos al interactuar con las gráficas circulares (PieChart).
 * </p>
 *
 * @author Asun Fernández Diez
 * @see ComparativeAnalysisViewModel
 * @see ComparativeAnalysisAdapter
 */
public class ComparativeAnalysisActivity extends AppCompatActivity {

    private ActivityComparativeAnalysisBinding binding;
    private ComparativeAnalysisViewModel viewModel;
    private ComparativeAnalysisAdapter adapter;

    /**
     * Se llama cuando se está iniciando la actividad.
     * Inicializa el enlace de vistas (ViewBinding), configura el ViewModel y desencadena
     * la configuración de la interfaz de usuario y los observadores.
     *
     * @param savedInstanceState Si la actividad se está reinicializando tras haber sido cerrada previamente,
     *                           este Bundle contiene los datos que suministró más recientemente en
     *                           {@link #onSaveInstanceState}. En caso contrario, es nulo.
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityComparativeAnalysisBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(ComparativeAnalysisViewModel.class);
        binding.setViewModel(viewModel);
        binding.setLifecycleOwner(this);

        setupUI();
        setObservers();
    }

    /**
     * Inicializa los componentes de la interfaz de usuario, adaptadores, escuchas de clics,
     * botones de alternancia (toggle buttons), la configuración del desplegable (spinner)
     * y los eventos de selección en las gráficas circulares de cada periodo.
     */
    private void setupUI() {
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new ComparativeAnalysisAdapter();
        adapter.setOnPieChartValueSelectedListener((state, category) -> {
            showExpenses(
                    viewModel.loadExpensesForPieCategory(category, state.pieEntries, state.startTime, state.endTime),
                    getString(R.string.expenses_list_dialog_title, category.getCategory())
            );
        });
        binding.rvComparative.setAdapter(adapter);

        binding.togglePeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.setPeriodType(checkedId == R.id.btnWeekly);
            }
        });

        viewModel.getPeriodOptions().observe(this, options -> {
            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, options);
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerPeriod.setAdapter(spinnerAdapter);
        });

        viewModel.getSelectedPeriodIndex().observe(this, index -> {
            if (binding.spinnerPeriod.getSelectedItemPosition() != index) {
                binding.spinnerPeriod.setSelection(index);
            }
        });

        binding.spinnerPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.selectPeriod(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * Configura los observadores de LiveData procedentes del ViewModel para actualizar la interfaz
     * de usuario de forma reactiva cuando cambian los estados comparativos o los datos.
     */
    private void setObservers() {
        viewModel.getComparativeStates().observe(this, states -> {
            if (states != null) {
                adapter.setItems(states);
            }
        });
    }

    /**
     * Muestra un diálogo flotante con la lista detallada de gastos pertenecientes a una categoría
     * seleccionada en la gráfica circular del periodo correspondiente.
     *
     * @param expenses LiveData que emite la lista de gastos filtrados por categoría y rango de fechas.
     * @param title    Título que se mostrará en la cabecera del diálogo de gastos.
     */
    private void showExpenses(LiveData<List<ExpenseWithCategory>> expenses, String title) {
        Observer<List<ExpenseWithCategory>> observer = new Observer<List<ExpenseWithCategory>>() {
            @Override
            public void onChanged(List<ExpenseWithCategory> result) {
                if (result == null) return;
                expenses.removeObserver(this);
                ExpenseListDialog.show(ComparativeAnalysisActivity.this, title, result);
            }
        };
        expenses.observe(this, observer);
    }
}
